package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentModelConfigQueryDTO;
import com.jycloud.api.agent.dto.AgentModelConfigSaveDTO;
import com.jycloud.api.agent.dto.AgentModelTestQueryDTO;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentModelTest;
import com.jycloud.api.agent.vo.AgentModelConfigAffectedAgentVO;
import com.jycloud.api.agent.vo.AgentModelTestResultVO;
import com.jycloud.api.user.constant.TableColumnEnum;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.service.agent.repository.mapper.AgentModelConfigMapper;
import com.jycloud.service.agent.repository.mapper.AgentModelTestMapper;
import com.jycloud.service.agent.service.AgentModelConfigService;
import com.jycloud.service.agent.support.AgentModelConfigValidator;
import com.jycloud.service.agent.support.AgentModelConnectionOutcome;
import com.jycloud.service.agent.support.AgentModelConnectionTester;
import com.jycloud.service.agent.support.AgentModelCredentialCipher;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.mp.utils.SortUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 租户模型接入配置业务实现。
 *
 * <p>调用链：AgentModelConfigController → 本类 → 租户用户服务/MCP模型连接测试/
 * AgentModelConfigMapper。API Key 只在创建、轮换、测试和运行解密时短暂出现。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AgentModelConfigServiceImpl extends ServiceImpl<AgentModelConfigMapper, AgentModelConfig> implements AgentModelConfigService {

    private final AgentModelCredentialCipher credentialCipher;
    private final AgentModelConnectionTester connectionTester;
    private final AgentModelTestMapper testRecordMapper;
    private final TableFieldHandlerService tableFieldHandlerService;

    /**
     * 分页查询当前租户模型配置，并回填创建人和更新人名称。
     */
    @Override
    public IPage<AgentModelConfig> pageByCondition(AgentModelConfigQueryDTO query) {
        AgentModelConfigQueryDTO safeQuery = query == null ? new AgentModelConfigQueryDTO() : query;
        LambdaQueryWrapper<AgentModelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(safeQuery.getStatus() != null, AgentModelConfig::getStatus, safeQuery.getStatus());
        String keyword = StringUtils.trimToNull(safeQuery.getKeyword());
        if (keyword != null) {
            wrapper.and(item -> item.like(AgentModelConfig::getConfigCode, keyword)
                    .or().like(AgentModelConfig::getConfigName, keyword)
                    .or().like(AgentModelConfig::getDescription, keyword));
        }
        Page<AgentModelConfig> page = new Page<>();
        SortUtil.handlePageSortMulti(safeQuery, page, "id", SortUtil.ORDER_DESC, false);
        IPage<AgentModelConfig> result = this.baseMapper.selectPage(page, wrapper);
        fillUserNames(result.getRecords());
        return result;
    }

    /**
     * 查询模型配置详情；返回前只回填用户名称，不解密 API Key。
     */
    @Override
    public AgentModelConfig getDetail(Long id) {
        AgentModelConfig modelConfig = getRequired(id);
        fillUserNames(List.of(modelConfig));
        return modelConfig;
    }

    /**
     * 创建模型配置草稿。
     *
     * <p>配置编码租户内唯一；API Key 使用租户和 configCode 作为加密关联数据，
     * 入库前必须是密文。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createModelConfig(AgentModelConfigSaveDTO dto) {
        AgentModelConfigValidator.validateSave(dto, true);
        ensureConfigCodeUnique(dto.getConfigCode(), null);
        String tenantId = currentTenantId();
        AgentModelConfig entity = toEntity(dto);
        entity.setCredentialCipher(credentialCipher.encrypt(
                dto.getApiKey().trim(), tenantId, entity.getConfigCode()));
        entity.setStatus(AgentConstant.MODEL_CONFIG_STATUS_DRAFT);
        if (!this.save(entity)) {
            throw new SysException("新增模型接入配置失败");
        }
        return entity.getId();
    }

    /**
     * 修改模型配置。configCode 不可变更；API Key 为空时保留原密文。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateModelConfig(Long id, AgentModelConfigSaveDTO dto) {
        AgentModelConfig existing = getRequired(id);
        AgentModelConfigValidator.validateSave(dto, false);
        if (!existing.getConfigCode().equals(dto.getConfigCode().trim())) {
            throw new SysException("配置编码创建后不允许修改");
        }
        ensureConfigCodeUnique(dto.getConfigCode(), id);
        AgentModelConfig update = toEntity(dto);
        update.setId(id);
        if (StringUtils.isNotBlank(dto.getApiKey())) {
            update.setCredentialCipher(credentialCipher.encrypt(
                    dto.getApiKey().trim(), existing.getTenantId(), existing.getConfigCode()));
        }
        if (!this.updateById(update)) {
            throw new SysException("修改模型接入配置失败");
        }
    }

    /**
     * 发布或停用模型配置。
     *
     * <p>未配置凭证不能发布；草稿不能直接停用。停用后新会话不可再绑定该配置，
     * 但历史 Agent 版本仍保留引用关系。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer targetStatus) {
        AgentModelConfig existing = getRequired(id);
        if (!AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED.equals(targetStatus)
                && !AgentConstant.MODEL_CONFIG_STATUS_DISABLED.equals(targetStatus)) {
            throw new SysException("模型接入配置状态仅支持发布或停用");
        }
        if (AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED.equals(targetStatus)
                && StringUtils.isBlank(existing.getCredentialCipher())) {
            throw new SysException("模型凭证未配置，不能发布");
        }
        if (AgentConstant.MODEL_CONFIG_STATUS_DRAFT.equals(existing.getStatus())
                && !AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED.equals(targetStatus)) {
            throw new SysException("草稿配置只能发布，不能直接停用");
        }
        AgentModelConfig update = new AgentModelConfig();
        update.setId(id);
        update.setStatus(targetStatus);
        if (!this.updateById(update)) {
            throw new SysException("修改模型接入配置状态失败");
        }
    }

    /**
     * 删除未被任何 Agent 版本引用的模型配置，避免发布版本失去可追溯配置。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteModelConfig(Long id) {
        AgentModelConfig existing = getRequired(id);
        long referenced = this.baseMapper.countAgentVersionReferences(id);
        if (referenced > 0) {
            throw new SysException("模型接入配置已被 " + referenced
                    + " 个 Agent 版本引用，不能删除，请查看受影响 Agent 后改用停用");
        }
        if (this.baseMapper.deleteById(id, currentUserId()) == 0) {
            throw new SysException("模型接入配置不存在或已删除");
        }
    }

    /**
     * 查询当前可绑定到新 Agent 版本的已发布且凭证未过期配置。
     */
    @Override
    public List<AgentModelConfig> listPublished() {
        return this.list(new LambdaQueryWrapper<AgentModelConfig>()
                .eq(AgentModelConfig::getStatus, AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED)
                .and(item -> item.isNull(AgentModelConfig::getCredentialExpiresAt)
                        .or()
                        .gt(AgentModelConfig::getCredentialExpiresAt, LocalDateTime.now()))
                .orderByAsc(AgentModelConfig::getConfigName)
                .orderByAsc(AgentModelConfig::getConfigCode));
    }

    /**
     * 查询引用指定模型配置的 Agent 版本，供停用和删除前影响分析。
     */
    @Override
    public List<AgentModelConfigAffectedAgentVO> listAffectedAgents(Long id) {
        getRequired(id);
        return this.baseMapper.selectAffectedAgents(id);
    }

    /**
     * 执行受控模型连接测试并写入独立测试记录。
     *
     * <p>凭证过期时直接记录失败，不访问外部模型；测试结果只保留脱敏错误。</p>
     */
    @Override
    public AgentModelTestResultVO testConnection(Long id, String modelName) {
        AgentModelConfig config = getRequired(id);
        String normalizedModel = StringUtils.trimToNull(modelName);
        if (normalizedModel == null) {
            throw new SysException("测试模型不能为空");
        }
        if (config.getAllowedModels() == null
                || !config.getAllowedModels().contains(normalizedModel)) {
            throw new SysException("测试模型不在当前配置的允许模型列表中");
        }

        AgentModelConnectionOutcome outcome;
        if (config.getCredentialExpiresAt() != null
                && !config.getCredentialExpiresAt().isAfter(LocalDateTime.now())) {
            outcome = AgentModelConnectionOutcome.failure(
                    null, 0, "MODEL_CREDENTIAL_EXPIRED", "模型凭证已过期");
        } else {
            String apiKey = credentialCipher.decrypt(
                    config.getCredentialCipher(), config.getTenantId(), config.getConfigCode());
            outcome = connectionTester.test(config.getBaseUrl(), apiKey, normalizedModel);
        }

        AgentModelTest record = new AgentModelTest();
        record.setModelConfigId(id);
        record.setModelName(normalizedModel);
        record.setResult(outcome.success() ? 1 : 0);
        record.setHttpStatus(outcome.httpStatus());
        record.setDurationMs(outcome.durationMs());
        record.setErrorCode(outcome.errorCode());
        record.setErrorMessage(outcome.errorMessage());
        record.setCreateUid(currentUserId());
        record.setCreateTime(LocalDateTime.now());
        if (testRecordMapper.insert(record) != 1) {
            throw new SysException("保存模型连接测试记录失败");
        }
        return AgentModelTestResultVO.from(record);
    }

    /**
     * 分页查询模型连接测试历史，按指定配置和结果过滤。
     */
    @Override
    public IPage<AgentModelTest> pageTestRecords(
            AgentModelTestQueryDTO query) {
        AgentModelTestQueryDTO safeQuery =
                query == null ? new AgentModelTestQueryDTO() : query;
        if (safeQuery.getModelConfigId() != null) {
            getRequired(safeQuery.getModelConfigId());
        }
        LambdaQueryWrapper<AgentModelTest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(safeQuery.getModelConfigId() != null,
                        AgentModelTest::getModelConfigId,
                        safeQuery.getModelConfigId())
                .eq(safeQuery.getResult() != null,
                        AgentModelTest::getResult, safeQuery.getResult())
                .ge(safeQuery.getStartTime() != null,
                        AgentModelTest::getCreateTime, safeQuery.getStartTime())
                .le(safeQuery.getEndTime() != null,
                        AgentModelTest::getCreateTime, safeQuery.getEndTime());
        Page<AgentModelTest> page = new Page<>();
        SortUtil.handlePageSortMulti(safeQuery, page, "id", SortUtil.ORDER_DESC, false);
        return testRecordMapper.selectPage(page, wrapper);
    }

    private AgentModelConfig getRequired(Long id) {
        AgentModelConfig entity = id == null ? null : this.getById(id);
        if (entity == null) {
            throw new SysException("模型接入配置不存在");
        }
        return entity;
    }

    private void ensureConfigCodeUnique(String configCode, Long excludeId) {
        String normalized = StringUtils.trim(configCode);
        long count = this.count(new LambdaQueryWrapper<AgentModelConfig>()
                .eq(AgentModelConfig::getConfigCode, normalized)
                .ne(excludeId != null, AgentModelConfig::getId, excludeId));
        if (count > 0) {
            throw new SysException("配置编码已存在");
        }
    }

    private AgentModelConfig toEntity(AgentModelConfigSaveDTO dto) {
        AgentModelConfig entity = new AgentModelConfig();
        entity.setConfigCode(StringUtils.trim(dto.getConfigCode()));
        entity.setConfigName(StringUtils.trim(dto.getConfigName()));
        entity.setDescription(StringUtils.trimToNull(dto.getDescription()));
        entity.setProtocol(dto.getProtocol());
        entity.setBaseUrl(AgentModelConfigValidator.normalizeBaseUrl(dto.getBaseUrl()));
        entity.setAllowedModels(AgentModelConfigValidator.normalizeModels(dto.getAllowedModels()));
        entity.setCredentialExpiresAt(dto.getCredentialExpiresAt());
        return entity;
    }

    /**
     * 批量回填创建人和更新人真实姓名。
     *
     * <p>展示字段回填失败不影响模型配置列表查询。</p>
     *
     * @param records 模型配置列表
     */
    private void fillUserNames(List<AgentModelConfig> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        TableFieldMapDto mapping = new TableFieldMapDto();
        mapping.setColumn(TableColumnEnum.USER.getCode());
        mapping.setFieldMap(Map.of(
                "createUid", "createUserName",
                "updateUid", "updateUserName"));
        try {
            tableFieldHandlerService.handleData(records, mapping);
        } catch (Exception e) {
            log.warn("回填模型配置创建人和更新人姓名失败", e);
        }
    }

    private static String currentTenantId() {
        String tenantId = UserContext.getTenantId();
        if (StringUtils.isBlank(tenantId)) {
            throw new SysException("无法获取当前租户");
        }
        return tenantId;
    }

    private static Long currentUserId() {
        String userId = UserContext.getUserId();
        return StringUtils.isBlank(userId) ? null : Long.valueOf(userId);
    }
}

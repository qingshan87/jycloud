package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentDefinitionQueryDTO;
import com.jycloud.api.agent.dto.AgentDefinitionSaveDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentDefinitionVO;
import com.jycloud.api.user.constant.TableColumnEnum;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentDefinitionService;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.mp.utils.SortUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 租户 Agent 定义业务实现。
 *
 * <p>调用链：AgentDefinitionController → 本类 → AgentDefinitionMapper/
 * AgentVersionMapper。租户条件由 MyBatis 租户插件追加，负责人固定为当前用户。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AgentDefinitionServiceImpl extends ServiceImpl<AgentDefinitionMapper, AgentDefinition> implements AgentDefinitionService {

    private final AgentVersionMapper versionMapper;
    private final TableFieldHandlerService tableFieldHandlerService;
    private final AgentVersionToolService versionToolService;

    /**
     * 分页查询 Agent，并批量补充草稿/当前发布版本摘要和负责人名称。
     */
    @Override
    public IPage<AgentDefinitionVO> pageByCondition(AgentDefinitionQueryDTO query) {
        AgentDefinitionQueryDTO safeQuery =
                query == null ? new AgentDefinitionQueryDTO() : query;
        LambdaQueryWrapper<AgentDefinition> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(safeQuery.getStatus() != null, AgentDefinition::getStatus, safeQuery.getStatus())
                .eq(safeQuery.getAccessMode() != null,
                        AgentDefinition::getAccessMode, safeQuery.getAccessMode());
        String keyword = StringUtils.trimToNull(safeQuery.getKeyword());
        if (keyword != null) {
            wrapper.and(item -> item.like(AgentDefinition::getAgentCode, keyword)
                    .or().like(AgentDefinition::getAgentName, keyword)
                    .or().like(AgentDefinition::getDescription, keyword));
        }
        Page<AgentDefinition> page = new Page<>();
        SortUtil.handlePageSortMulti(safeQuery, page, "sort", SortUtil.ORDER_ASC, false);
        IPage<AgentDefinition> entityPage = this.baseMapper.selectPage(page, wrapper);
        Map<Long, List<AgentVersion>> versionMap = loadVersionMap(
                entityPage.getRecords().stream().map(AgentDefinition::getId).toList());
        IPage<AgentDefinitionVO> result = entityPage.convert(entity ->
                toVO(entity, versionMap.getOrDefault(entity.getId(), Collections.emptyList())));
        fillOwnerUserName(result.getRecords());
        return result;
    }

    /**
     * 查询 Agent 详情和当前有效版本摘要。
     */
    @Override
    public AgentDefinitionVO getDetail(Long id) {
        AgentDefinition entity = getRequired(id);
        List<AgentVersion> versions = versionMapper.selectList(
                new LambdaQueryWrapper<AgentVersion>()
                        .eq(AgentVersion::getAgentId, id)
                        .in(AgentVersion::getStatus,
                                AgentConstant.AGENT_VERSION_STATUS_DRAFT,
                                AgentConstant.AGENT_VERSION_STATUS_PUBLISHED)
                        .orderByDesc(AgentVersion::getVersionNo));
        return toVO(entity, versions);
    }

    /**
     * 创建草稿 Agent；编码在租户内唯一，负责人取当前登录用户。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDefinition(AgentDefinitionSaveDTO dto) {
        ensureCodeUnique(dto.getAgentCode(), null);
        Long ownerUserId = currentUserId();
        if (ownerUserId == null) {
            throw new SysException("无法获取Agent负责人");
        }
        AgentDefinition entity = toEntity(dto, false);
        entity.setOwnerUserId(ownerUserId);
        entity.setStatus(AgentConstant.AGENT_STATUS_DRAFT);
        if (!this.save(entity)) {
            throw new SysException("新增Agent失败");
        }
        return entity.getId();
    }

    /**
     * 修改草稿 Agent 基础信息；Agent 编码创建后不可变化。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDefinition(Long id, AgentDefinitionSaveDTO dto) {
        AgentDefinition existing = getRequired(id);
        if (!AgentConstant.AGENT_STATUS_DRAFT.equals(existing.getStatus())) {
            throw new SysException("已发布或已停用的Agent请在智能体开发中创建新版本");
        }
        if (!existing.getAgentCode().equals(StringUtils.trim(dto.getAgentCode()))) {
            throw new SysException("Agent编码创建后不允许修改");
        }
        ensureCodeUnique(dto.getAgentCode(), id);
        AgentDefinition update = toEntity(dto, true);
        update.setId(id);
        if (!this.updateById(update)) {
            throw new SysException("修改Agent失败");
        }
    }

    /**
     * 启用或停用 Agent；启用前必须存在唯一的当前发布版本。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer targetStatus) {
        AgentDefinition existing = getRequired(id);
        boolean enable = AgentConstant.AGENT_STATUS_PUBLISHED.equals(targetStatus);
        boolean disable = AgentConstant.AGENT_STATUS_DISABLED.equals(targetStatus);
        if (!enable && !disable) {
            throw new SysException("Agent状态仅支持启用或停用");
        }
        if (existing.getStatus().equals(targetStatus)) {
            return;
        }
        long currentCount = versionMapper.selectCount(
                new LambdaQueryWrapper<AgentVersion>()
                        .eq(AgentVersion::getAgentId, id)
                        .eq(AgentVersion::getStatus,
                                AgentConstant.AGENT_VERSION_STATUS_PUBLISHED));
        if (currentCount == 0) {
            throw new SysException("Agent没有当前发布版本，不能启用");
        }
        AgentDefinition update = new AgentDefinition();
        update.setId(id);
        update.setStatus(targetStatus);
        if (!this.updateById(update)) {
            throw new SysException("修改Agent状态失败");
        }
    }

    /**
     * 删除从未发布的草稿 Agent，并同步清理其草稿版本和工具绑定。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDefinition(Long id) {
        AgentDefinition existing = getRequired(id);
        if (!AgentConstant.AGENT_STATUS_DRAFT.equals(existing.getStatus())) {
            throw new SysException("只能删除草稿状态的Agent");
        }
        long publishedCount = versionMapper.selectCount(
                new LambdaQueryWrapper<AgentVersion>()
                        .eq(AgentVersion::getAgentId, id)
                        .in(AgentVersion::getStatus,
                                AgentConstant.AGENT_VERSION_STATUS_PUBLISHED,
                                AgentConstant.AGENT_VERSION_STATUS_HISTORICAL));
        if (publishedCount > 0) {
            throw new SysException("Agent存在已发布或历史版本，不能删除");
        }
        Long userId = currentUserId();
        versionToolService.deleteByAgentDraftVersions(id);
        versionMapper.deleteDraftsByAgentId(id, userId);
        if (this.baseMapper.deleteById(id, userId) == 0) {
            throw new SysException("Agent不存在或已删除");
        }
    }

    /**
     * 读取当前租户内的 Agent，不存在时 fail closed。
     */
    private AgentDefinition getRequired(Long id) {
        AgentDefinition entity = id == null ? null : this.getById(id);
        if (entity == null) {
            throw new SysException("Agent不存在");
        }
        return entity;
    }

    /**
     * 校验 Agent 编码在租户内唯一，排除当前更新记录。
     */
    private void ensureCodeUnique(String agentCode, Long excludeId) {
        String normalized = StringUtils.trim(agentCode);
        long count = this.count(new LambdaQueryWrapper<AgentDefinition>()
                .eq(AgentDefinition::getAgentCode, normalized)
                .ne(excludeId != null, AgentDefinition::getId, excludeId));
        if (count > 0) {
            throw new SysException("Agent编码已存在");
        }
    }

    private Map<Long, List<AgentVersion>> loadVersionMap(List<Long> agentIds) {
        if (agentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<AgentVersion> versions = versionMapper.selectList(
                new LambdaQueryWrapper<AgentVersion>()
                        .in(AgentVersion::getAgentId, agentIds)
                        .in(AgentVersion::getStatus,
                                AgentConstant.AGENT_VERSION_STATUS_DRAFT,
                                AgentConstant.AGENT_VERSION_STATUS_PUBLISHED)
                        .orderByDesc(AgentVersion::getVersionNo));
        return versions.stream().collect(Collectors.groupingBy(
                AgentVersion::getAgentId, Collectors.mapping(Function.identity(), Collectors.toList())));
    }

    /**
     * 按负责人用户ID批量回填真实姓名。
     *
     * <p>展示字段回填失败不影响 Agent 列表查询。</p>
     *
     * @param records Agent定义列表
     */
    private void fillOwnerUserName(List<AgentDefinitionVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        TableFieldMapDto mapping = new TableFieldMapDto();
        mapping.setColumn(TableColumnEnum.USER.getCode());
        mapping.setFieldMap(Map.of("ownerUserId", "ownerUserName"));
        try {
            tableFieldHandlerService.handleData(records, mapping);
        } catch (Exception e) {
            log.warn("回填Agent负责人姓名失败", e);
        }
    }

    private static AgentDefinitionVO toVO(
            AgentDefinition entity, List<AgentVersion> versions) {
        AgentDefinitionVO vo = AgentDefinitionVO.from(entity);
        for (AgentVersion version : versions) {
            if (AgentConstant.AGENT_VERSION_STATUS_DRAFT.equals(version.getStatus())
                    && vo.getDraftVersionId() == null) {
                vo.setDraftVersionId(version.getId());
            }
            if (AgentConstant.AGENT_VERSION_STATUS_PUBLISHED.equals(version.getStatus())
                    && vo.getCurrentVersionId() == null) {
                vo.setCurrentVersionId(version.getId());
                vo.setCurrentVersionNo(version.getVersionNo());
                vo.setCurrentModelName(version.getModelName());
            }
        }
        return vo;
    }

    private static AgentDefinition toEntity(
            AgentDefinitionSaveDTO dto, boolean updating) {
        AgentDefinition entity = new AgentDefinition();
        entity.setAgentCode(StringUtils.trim(dto.getAgentCode()));
        entity.setAgentName(StringUtils.trim(dto.getAgentName()));
        entity.setDescription(StringUtils.trimToNull(dto.getDescription()));
        entity.setIcon(StringUtils.trimToNull(dto.getIcon()));
        entity.setAccessMode(dto.getAccessMode());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        if (updating) {
            entity.setOwnerUserId(null);
        }
        return entity;
    }

    private static Long currentUserId() {
        String userId = UserContext.getUserId();
        return StringUtils.isBlank(userId) ? null : Long.valueOf(userId);
    }
}

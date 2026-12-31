package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentVersionPublishDTO;
import com.jycloud.api.agent.dto.AgentVersionQueryDTO;
import com.jycloud.api.agent.dto.AgentVersionSaveDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentVersionVO;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentModelConfigService;
import com.jycloud.service.agent.service.AgentVersionService;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.service.agent.support.AgentVersionValidator;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.common.util.CommonUtil;
import com.jycloud.tool.mp.utils.SortUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Agent 不可变版本业务实现。
 *
 * <p>调用链：AgentVersionController → 本类 → AgentDefinitionMapper/
 * AgentVersionMapper/AgentModelConfigService/AgentVersionToolService。
 * Agent 定义行锁将版本号分配、草稿保存和发布串行化。</p>
 */
@Service
@RequiredArgsConstructor
public class AgentVersionServiceImpl extends ServiceImpl<AgentVersionMapper, AgentVersion> implements AgentVersionService {

    private final AgentDefinitionMapper definitionMapper;
    private final AgentModelConfigService modelConfigService;
    private final AgentVersionToolService versionToolService;

    /**
     * 分页查询指定 Agent 的版本；查询前校验 Agent 存在。
     */
    @Override
    public IPage<AgentVersionVO> pageByCondition(AgentVersionQueryDTO query) {
        requireDefinition(query == null ? null : query.getAgentId());
        LambdaQueryWrapper<AgentVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentVersion::getAgentId, query.getAgentId())
                .eq(query.getStatus() != null, AgentVersion::getStatus, query.getStatus());
        Page<AgentVersion> page = new Page<>();
        SortUtil.handlePageSortMulti(query, page, "versionNo", SortUtil.ORDER_DESC, true);
        return this.baseMapper.selectPage(page, wrapper).convert(AgentVersionVO::from);
    }

    /**
     * 查询版本快照详情。
     */
    @Override
    public AgentVersionVO getDetail(Long id) {
        return AgentVersionVO.from(getRequired(id));
    }

    /**
     * 覆盖当前草稿或创建新草稿。
     *
     * <p>同一 Agent 最多一个草稿；无草稿时使用历史最大 version_no + 1。
     * 草稿保存前校验模型配置和模型名称绑定。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveDraft(AgentVersionSaveDTO dto) {
        requireDefinitionForUpdate(dto.getAgentId());
        validateBindings(dto);
        List<AgentVersion> drafts = listDrafts(dto.getAgentId());
        if (drafts.size() > 1) {
            throw new SysException("Agent存在多个草稿版本，请先处理异常数据");
        }

        AgentVersion entity = toEntity(dto);
        if (drafts.size() == 1) {
            entity.setId(drafts.get(0).getId());
            entity.setVersionNo(drafts.get(0).getVersionNo());
            entity.setStatus(AgentConstant.AGENT_VERSION_STATUS_DRAFT);
            if (!this.updateById(entity)) {
                throw new SysException("保存Agent草稿失败");
            }
            return entity.getId();
        }

        int maxVersionNo = this.baseMapper.selectMaxVersionNo(dto.getAgentId());
        entity.setVersionNo(maxVersionNo + 1);
        entity.setStatus(AgentConstant.AGENT_VERSION_STATUS_DRAFT);
        if (!this.save(entity)) {
            throw new SysException("创建Agent草稿失败");
        }
        return entity.getId();
    }

    /**
     * 删除当前唯一草稿及其工具绑定，不影响发布和历史版本。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDraft(Long agentId) {
        requireDefinitionForUpdate(agentId);
        List<AgentVersion> drafts = listDrafts(agentId);
        if (drafts.isEmpty()) {
            throw new SysException("当前没有可删除的Agent草稿");
        }
        if (drafts.size() > 1) {
            throw new SysException("Agent存在多个草稿版本，请先处理异常数据");
        }
        Long userId = CommonUtil.stringToLong(UserContext.getUserId());
        versionToolService.deleteByVersionId(drafts.get(0).getId());
        if (this.baseMapper.deleteDraftsByAgentId(agentId, userId) != 1) {
            throw new SysException("删除Agent草稿失败");
        }
    }

    /**
     * 发布草稿版本。
     *
     * <p>先锁 Agent 定义，再锁定并重新读取草稿；旧当前版本转历史发布，
     * 新版本转当前发布，并同步 Agent 展示快照。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(AgentVersionPublishDTO dto) {
        AgentVersion preliminaryVersion = getRequired(dto.getVersionId());
        AgentDefinition definition =
                requireDefinitionForUpdate(preliminaryVersion.getAgentId());
        /*
         * 草稿内容可能被并发保存。取得 Agent 定义锁后必须重新锁定并读取版本，
         * 确保发布的是锁内最新快照，而不是加锁前读取到的旧数据。
         */
        AgentVersion version = this.baseMapper.selectByIdForUpdate(dto.getVersionId());
        if (version == null) {
            throw new SysException("Agent版本不存在");
        }
        if (!AgentConstant.AGENT_VERSION_STATUS_DRAFT.equals(version.getStatus())) {
            throw new SysException("只有草稿版本可以发布");
        }

        AgentModelConfig modelConfig = modelConfigService.getDetail(version.getModelConfigId());
        AgentVersionValidator.validateModelBinding(modelConfig, version.getModelName());
        versionToolService.validateBindingsForPublish(version.getId());
        Long userId = CommonUtil.stringToLong(UserContext.getUserId());
        LocalDateTime publishedTime = LocalDateTime.now();

        this.baseMapper.update(null, new LambdaUpdateWrapper<AgentVersion>()
                .eq(AgentVersion::getAgentId, version.getAgentId())
                .eq(AgentVersion::getStatus, AgentConstant.AGENT_VERSION_STATUS_PUBLISHED)
                .set(AgentVersion::getStatus, AgentConstant.AGENT_VERSION_STATUS_HISTORICAL)
                .set(AgentVersion::getUpdateUid, userId)
                .set(AgentVersion::getUpdateTime, publishedTime));

        AgentVersion publishUpdate = new AgentVersion();
        publishUpdate.setId(version.getId());
        publishUpdate.setStatus(AgentConstant.AGENT_VERSION_STATUS_PUBLISHED);
        publishUpdate.setConfigHash(AgentVersionValidator.configHash(version));
        publishUpdate.setReleaseNote(StringUtils.trimToNull(dto.getReleaseNote()));
        publishUpdate.setPublishedUid(userId);
        publishUpdate.setPublishedTime(publishedTime);
        if (!this.updateById(publishUpdate)) {
            throw new SysException("发布Agent版本失败");
        }

        AgentDefinition definitionUpdate = new AgentDefinition();
        definitionUpdate.setId(definition.getId());
        definitionUpdate.setAgentName(version.getAgentNameSnapshot());
        definitionUpdate.setDescription(version.getDescriptionSnapshot());
        definitionUpdate.setIcon(version.getIconSnapshot());
        definitionUpdate.setStatus(AgentConstant.AGENT_STATUS_PUBLISHED);
        if (definitionMapper.updateById(definitionUpdate) != 1) {
            throw new SysException("更新Agent发布状态失败");
        }
    }

    /**
     * 保存草稿前校验当前模型配置和具体模型是否仍可绑定。
     */
    private void validateBindings(AgentVersionSaveDTO dto) {
        AgentModelConfig modelConfig = modelConfigService.getDetail(dto.getModelConfigId());
        AgentVersionValidator.validateModelBinding(modelConfig, dto.getModelName());
    }

    private AgentVersion getRequired(Long id) {
        AgentVersion entity = id == null ? null : this.getById(id);
        if (entity == null) {
            throw new SysException("Agent版本不存在");
        }
        return entity;
    }

    /**
     * 读取 Agent 定义普通快照；不存在时 fail closed。
     */
    private AgentDefinition requireDefinition(Long id) {
        AgentDefinition definition =
                id == null ? null : definitionMapper.selectById(id);
        if (definition == null) {
            throw new SysException("Agent不存在");
        }
        return definition;
    }

    /**
     * 锁定 Agent 定义，用于版本号和发布状态串行化。
     */
    private AgentDefinition requireDefinitionForUpdate(Long id) {
        AgentDefinition definition =
                id == null ? null : definitionMapper.selectByIdForUpdate(id);
        if (definition == null) {
            throw new SysException("Agent不存在");
        }
        return definition;
    }

    private List<AgentVersion> listDrafts(Long agentId) {
        return this.list(new LambdaQueryWrapper<AgentVersion>()
                .eq(AgentVersion::getAgentId, agentId)
                .eq(AgentVersion::getStatus, AgentConstant.AGENT_VERSION_STATUS_DRAFT));
    }

    private static AgentVersion toEntity(AgentVersionSaveDTO dto) {
        AgentVersion entity = new AgentVersion();
        entity.setAgentId(dto.getAgentId());
        entity.setAgentNameSnapshot(StringUtils.trim(dto.getAgentName()));
        entity.setDescriptionSnapshot(StringUtils.trimToNull(dto.getDescription()));
        entity.setIconSnapshot(StringUtils.trimToNull(dto.getIcon()));
        entity.setModelConfigId(dto.getModelConfigId());
        entity.setModelName(StringUtils.trim(dto.getModelName()));
        entity.setModelParams(dto.getModelParams());
        entity.setSystemPrompt(dto.getSystemPrompt());
        entity.setWelcomeMessage(StringUtils.trimToNull(dto.getWelcomeMessage()));
        entity.setSuggestedPrompts(normalizeSuggestedPrompts(dto.getSuggestedPrompts()));
        entity.setRuntimeConfig(dto.getRuntimeConfig());
        return entity;
    }

    private static List<String> normalizeSuggestedPrompts(List<String> prompts) {
        if (prompts == null || prompts.isEmpty()) {
            return null;
        }
        Set<String> values = new LinkedHashSet<>();
        for (String prompt : prompts) {
            String normalized = StringUtils.trimToNull(prompt);
            if (normalized != null) {
                values.add(normalized);
            }
        }
        return values.isEmpty() ? null : new ArrayList<>(values);
    }

}

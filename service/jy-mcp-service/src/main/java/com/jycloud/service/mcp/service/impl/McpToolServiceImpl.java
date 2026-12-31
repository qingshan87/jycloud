package com.jycloud.service.mcp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.mcp.dto.McpToolQueryDTO;
import com.jycloud.api.mcp.dto.McpToolSaveDTO;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.service.mcp.event.McpToolChangedEvent;
import com.jycloud.service.mcp.repository.mapper.McpToolMapper;
import com.jycloud.service.mcp.service.McpToolService;
import com.jycloud.service.mcp.support.McpToolValidator;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.common.util.DtoEntityUtil;
import com.jycloud.tool.mp.utils.SortUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.List;

/**
 * <p>
 * MCP 工具服务实现类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Service
@RequiredArgsConstructor
public class McpToolServiceImpl extends ServiceImpl<McpToolMapper, McpTool> implements McpToolService {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public IPage<McpTool> pageByCondition(McpToolQueryDTO query) {
        McpToolQueryDTO safeQuery = query == null ? new McpToolQueryDTO() : query;
        if (StringUtils.isNotBlank(safeQuery.getHttpMethod())) {
            safeQuery.setHttpMethod(StringUtils.upperCase(StringUtils.trim(safeQuery.getHttpMethod())));
        }
        McpTool entity = DtoEntityUtil.trans(safeQuery, McpTool.class);
        LambdaQueryWrapper<McpTool> wrapper = new LambdaQueryWrapper<>(entity);
        String keyword = StringUtils.trimToNull(safeQuery.getKeyword());
        if (keyword != null) {
            wrapper.and(item -> item.like(McpTool::getToolCode, keyword)
                    .or().like(McpTool::getToolName, keyword)
                    .or().like(McpTool::getDescription, keyword));
        }

        Page<McpTool> page = new Page<>();
        SortUtil.handlePageSortMulti(safeQuery, page, "id", SortUtil.ORDER_DESC, false);
        Page<McpTool> result = this.baseMapper.selectPage(page, wrapper);
        return result;
    }

    @Override
    public McpTool getDetail(Long id) {
        return getRequired(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTool(McpToolSaveDTO dto) {
        McpToolValidator.validate(dto);
        ensureCodeUnique(dto.getToolCode(), null);
        McpTool tool = toEntity(dto);
        if (!this.save(tool)) {
            throw new SysException("新增 MCP 工具失败");
        }
        eventPublisher.publishEvent(new McpToolChangedEvent(tool.getId()));
        return tool.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTool(Long id, McpToolSaveDTO dto) {
        getRequired(id);
        McpToolValidator.validate(dto);
        ensureCodeUnique(dto.getToolCode(), id);
        McpTool tool = toEntity(dto);
        tool.setId(id);
        if (!this.updateById(tool)) {
            throw new SysException("修改 MCP 工具失败");
        }
        eventPublisher.publishEvent(new McpToolChangedEvent(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Byte status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new SysException("status 仅支持 1=启用、0=停用");
        }
        getRequired(id);
        McpTool tool = new McpTool();
        tool.setId(id);
        tool.setStatus(status);
        if (!this.updateById(tool)) {
            throw new SysException("修改 MCP 工具状态失败");
        }
        eventPublisher.publishEvent(new McpToolChangedEvent(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTool(Long id) {
        getRequired(id);
        if (this.baseMapper.deleteById(id, currentUserId()) == 0) {
            throw new SysException("MCP 工具不存在或已删除");
        }
        eventPublisher.publishEvent(new McpToolChangedEvent(id));
    }

    @Override
    public List<McpTool> listEnabled() {
        return this.list(new LambdaQueryWrapper<McpTool>()
                .eq(McpTool::getStatus, (byte) 1)
                .orderByAsc(McpTool::getToolCode));
    }

    @Override
    public List<McpTool> listEnabledByIds(Collection<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return List.of();
        }
        return this.list(new LambdaQueryWrapper<McpTool>()
                .in(McpTool::getId, ids)
                .eq(McpTool::getStatus, (byte) 1)
                .orderByAsc(McpTool::getToolCode));
    }

    private McpTool getRequired(Long id) {
        McpTool tool = id == null ? null : this.getById(id);
        if (tool == null) {
            throw new SysException("MCP 工具不存在");
        }
        return tool;
    }

    private void ensureCodeUnique(String toolCode, Long excludeId) {
        LambdaQueryWrapper<McpTool> wrapper = new LambdaQueryWrapper<McpTool>()
                .eq(McpTool::getToolCode, toolCode)
                .ne(excludeId != null, McpTool::getId, excludeId);
        if (this.count(wrapper) > 0) {
            throw new SysException("toolCode 已存在");
        }
    }

    private McpTool toEntity(McpToolSaveDTO dto) {
        McpTool tool = new McpTool();
        tool.setToolCode(dto.getToolCode());
        tool.setToolName(dto.getToolName());
        tool.setDescription(dto.getDescription());
        tool.setClientId(dto.getClientId());
        tool.setTargetType(dto.getTargetType());
        tool.setTargetService(dto.getTargetService());
        tool.setBaseUrl(dto.getBaseUrl());
        tool.setHttpMethod(dto.getHttpMethod());
        tool.setUrlTemplate(dto.getUrlTemplate());
        tool.setContentType(dto.getContentType());
        tool.setAuthType(dto.getAuthType());
        tool.setParamFields(dto.getParamFields());
        tool.setUpstreamConfig(dto.getUpstreamConfig());
        tool.setResponseSpec(dto.getResponseSpec());
        tool.setStatus(dto.getStatus());
        return tool;
    }

    private Long currentUserId() {
        String userId = UserContext.getUserId();
        return StringUtils.isBlank(userId) ? null : Long.valueOf(userId);
    }
}

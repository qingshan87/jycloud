package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentVersionToolItemDTO;
import com.jycloud.api.agent.dto.AgentVersionToolSaveDTO;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.entity.AgentVersionTool;
import com.jycloud.api.agent.vo.AgentToolOptionVO;
import com.jycloud.api.agent.vo.AgentVersionToolVO;
import com.jycloud.api.mcp.client.IMcpToolClient;
import com.jycloud.api.mcp.vo.McpToolOptionVO;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionToolMapper;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.common.util.CommonUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Agent 版本工具绑定业务实现。
 *
 * <p>调用链：AgentVersionToolController → 本类 → jy-mcp IMcpToolClient 和
 * t_agent_version_tool。保存和发布都只允许绑定当前发布人可访问的 MCP 工具。</p>
 */
@Service
@RequiredArgsConstructor
public class AgentVersionToolServiceImpl
        extends ServiceImpl<AgentVersionToolMapper, AgentVersionTool>
        implements AgentVersionToolService {

    private final AgentVersionMapper versionMapper;
    private final AgentDefinitionMapper definitionMapper;
    private final IMcpToolClient mcpToolClient;

    /**
     * 查询当前用户可绑定到 Agent 草稿的 MCP 工具，并支持编码/名称/描述过滤。
     */
    @Override
    public List<AgentToolOptionVO> listAvailableTools(String keyword) {
        String normalizedKeyword = StringUtils.lowerCase(StringUtils.trimToNull(keyword));
        return loadAccessibleTools().stream()
                .filter(tool -> matchesKeyword(tool, normalizedKeyword))
                .map(AgentVersionToolServiceImpl::toOptionVO)
                .toList();
    }

    /**
     * 查询版本已绑定的工具快照。
     */
    @Override
    public List<AgentVersionToolVO> listByVersionId(Long versionId) {
        requireVersion(versionId);
        return this.list(new LambdaQueryWrapper<AgentVersionTool>()
                        .eq(AgentVersionTool::getAgentVersionId, versionId)
                        .orderByAsc(AgentVersionTool::getToolCode))
                .stream()
                .map(AgentVersionToolVO::from)
                .toList();
    }

    /**
     * 覆盖保存草稿版本的工具绑定。
     *
     * <p>只有草稿可修改；工具必须来自当前 jy-mcp 可访问列表，并校验
     * toolId/toolCode 一致和重复绑定。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveBindings(AgentVersionToolSaveDTO dto) {
        AgentVersion preliminary = requireVersion(dto.getVersionId());
        if (definitionMapper.selectByIdForUpdate(preliminary.getAgentId()) == null) {
            throw new SysException("Agent不存在");
        }
        AgentVersion version = versionMapper.selectByIdForUpdate(dto.getVersionId());
        if (version == null) {
            throw new SysException("Agent版本不存在");
        }
        if (!AgentConstant.AGENT_VERSION_STATUS_DRAFT.equals(version.getStatus())) {
            throw new SysException("只有Agent草稿版本可以修改工具绑定");
        }

        Map<Long, McpToolOptionVO> accessibleTools = accessibleToolMap();
        Set<String> identities = new HashSet<>();
        for (AgentVersionToolItemDTO item : dto.getTools()) {
            if (!AgentConstant.AGENT_TOOL_SOURCE_MCP.equals(item.getToolSource())) {
                throw new SysException("当前仅支持绑定JYCloud MCP工具");
            }
            String identity = item.getToolSource() + ":" + StringUtils.trim(item.getToolCode());
            if (!identities.add(identity)) {
                throw new SysException("工具重复绑定：" + item.getToolCode());
            }
            McpToolOptionVO tool = accessibleTools.get(item.getToolId());
            if (tool == null || !StringUtils.equals(tool.getToolCode(), item.getToolCode())) {
                throw new SysException("工具不存在、已停用或当前用户无权使用：" + item.getToolCode());
            }
        }

        Long userId = CommonUtil.stringToLong(UserContext.getUserId());
        this.baseMapper.deleteByVersionId(dto.getVersionId(), userId);
        for (AgentVersionToolItemDTO item : dto.getTools()) {
            McpToolOptionVO source = accessibleTools.get(item.getToolId());
            AgentVersionTool entity = new AgentVersionTool();
            entity.setAgentVersionId(dto.getVersionId());
            entity.setToolSource(AgentConstant.AGENT_TOOL_SOURCE_MCP);
            entity.setToolId(source.getId());
            entity.setToolCode(source.getToolCode());
            entity.setToolName(source.getToolName());
            entity.setExecutionMode(item.getExecutionMode());
            if (!this.save(entity)) {
                throw new SysException("保存Agent工具绑定失败");
            }
        }
    }

    /**
     * 发布前重新校验绑定工具仍可用且发布人仍有权限；无绑定工具时允许发布。
     */
    @Override
    public void validateBindingsForPublish(Long versionId) {
        List<AgentVersionTool> bindings = this.list(new LambdaQueryWrapper<AgentVersionTool>()
                .eq(AgentVersionTool::getAgentVersionId, versionId));
        if (bindings.isEmpty()) {
            return;
        }
        Map<Long, McpToolOptionVO> accessibleTools = accessibleToolMap();
        for (AgentVersionTool binding : bindings) {
            McpToolOptionVO tool = accessibleTools.get(binding.getToolId());
            if (tool == null || !StringUtils.equals(tool.getToolCode(), binding.getToolCode())) {
                throw new SysException("版本绑定的工具不可用或当前用户无权发布："
                        + binding.getToolCode());
            }
        }
    }

    /**
     * 逻辑删除指定版本的全部工具绑定。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByVersionId(Long versionId) {
        Long userId = CommonUtil.stringToLong(UserContext.getUserId());
        this.baseMapper.deleteByVersionId(versionId, userId);
    }

    /**
     * 删除 Agent 全部草稿版本的绑定，用于删除未发布 Agent。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAgentDraftVersions(Long agentId) {
        Long userId = CommonUtil.stringToLong(UserContext.getUserId());
        this.baseMapper.deleteByAgentDraftVersions(agentId, userId);
    }

    private AgentVersion requireVersion(Long versionId) {
        AgentVersion version = versionId == null ? null : versionMapper.selectById(versionId);
        if (version == null) {
            throw new SysException("Agent版本不存在");
        }
        return version;
    }

    private Map<Long, McpToolOptionVO> accessibleToolMap() {
        return loadAccessibleTools().stream()
                .filter(tool -> tool.getId() != null)
                .collect(Collectors.toMap(
                        McpToolOptionVO::getId,
                        Function.identity(),
                        (left, right) -> left));
    }

    private List<McpToolOptionVO> loadAccessibleTools() {
        ServerResponse<List<McpToolOptionVO>> response = mcpToolClient.listAccessibleTools();
        if (!ServerResponse.isSuccess(response) || response.getData() == null) {
            String message = response == null ? "MCP工具服务不可用" : response.getMsg();
            throw new SysException("查询可用MCP工具失败：" + StringUtils.defaultIfBlank(message, "未知错误"));
        }
        return response.getData();
    }

    private static boolean matchesKeyword(McpToolOptionVO tool, String keyword) {
        if (keyword == null) {
            return true;
        }
        return StringUtils.contains(StringUtils.lowerCase(tool.getToolCode()), keyword)
                || StringUtils.contains(StringUtils.lowerCase(tool.getToolName()), keyword)
                || StringUtils.contains(StringUtils.lowerCase(tool.getDescription()), keyword);
    }

    private static AgentToolOptionVO toOptionVO(McpToolOptionVO tool) {
        AgentToolOptionVO vo = new AgentToolOptionVO();
        vo.setId(tool.getId());
        vo.setToolCode(tool.getToolCode());
        vo.setToolName(tool.getToolName());
        vo.setDescription(tool.getDescription());
        vo.setClientId(tool.getClientId());
        vo.setHttpMethod(tool.getHttpMethod());
        return vo;
    }
}

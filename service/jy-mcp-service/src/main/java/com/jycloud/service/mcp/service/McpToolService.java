package com.jycloud.service.mcp.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.mcp.dto.McpToolQueryDTO;
import com.jycloud.api.mcp.dto.McpToolSaveDTO;
import com.jycloud.api.mcp.entity.McpTool;

import java.util.Collection;
import java.util.List;

/**
 * <p>
 * MCP 工具服务类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
public interface McpToolService extends IService<McpTool> {

    /**
     * 条件分页查询 MCP 工具
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<McpTool> pageByCondition(McpToolQueryDTO query);

    /**
     * 查询工具详情，不存在时抛出业务异常。
     *
     * @param id 主键
     * @return 工具详情
     */
    McpTool getDetail(Long id);

    /**
     * 新增 MCP 工具
     *
     * @param dto 工具配置
     * @return 新增工具主键
     */
    Long createTool(McpToolSaveDTO dto);

    /**
     * 修改 MCP 工具
     *
     * @param id  主键
     * @param dto 工具配置
     */
    void updateTool(Long id, McpToolSaveDTO dto);

    /**
     * 修改 MCP 工具状态
     *
     * @param id     主键
     * @param status 状态
     */
    void changeStatus(Long id, Byte status);

    /**
     * 删除 MCP 工具
     *
     * @param id 主键
     */
    void deleteTool(Long id);

    /**
     * 查询全部启用工具
     *
     * @return 工具列表
     */
    List<McpTool> listEnabled();

    /**
     * 查询指定 ID 中的启用工具
     *
     * @param ids 工具 ID 集合
     * @return 工具列表
     */
    List<McpTool> listEnabledByIds(Collection<Long> ids);
}

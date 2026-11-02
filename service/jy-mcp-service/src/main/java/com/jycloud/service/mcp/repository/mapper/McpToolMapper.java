package com.jycloud.service.mcp.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.mcp.entity.McpTool;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * MCP 工具 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Mapper
public interface McpToolMapper extends BaseMapper<McpTool> {

    /**
     * 逻辑删除 MCP 工具
     *
     * @param id        主键
     * @param deleteUid 删除人 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id,
                   @Param("deleteUid") Long deleteUid);
}

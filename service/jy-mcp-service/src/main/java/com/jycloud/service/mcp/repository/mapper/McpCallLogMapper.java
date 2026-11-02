package com.jycloud.service.mcp.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.mcp.entity.McpCallLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * MCP 调用审计 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Mapper
public interface McpCallLogMapper extends BaseMapper<McpCallLog> {
}

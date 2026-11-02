package com.jycloud.service.mcp.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.mcp.entity.McpRoleTool;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * MCP 角色工具授权 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Mapper
public interface McpRoleToolMapper extends BaseMapper<McpRoleTool> {

    /**
     * 逻辑删除角色工具授权
     *
     * @param id        主键
     * @param deleteUid 删除人 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id,
                   @Param("deleteUid") Long deleteUid);
}

package com.jycloud.service.mcp.repository.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.mcp.entity.McpUserApiKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * <p>
 * MCP 用户 API Key Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Mapper
public interface McpUserApiKeyMapper extends BaseMapper<McpUserApiKey> {

    /**
     * 逻辑删除 MCP API Key
     *
     * @param id        主键
     * @param deleteUid 删除人 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id,
                   @Param("deleteUid") Long deleteUid);

    @InterceptorIgnore(tenantLine = "true")
    McpUserApiKey selectByKeyHash(@Param("keyHash") String keyHash);

    /**
     * 节流更新最近使用时间，避免每次鉴权都产生一次写操作。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateLastUsedIfNecessary(@Param("id") Long id,
                                  @Param("keyHash") String keyHash,
                                  @Param("lastUsedAt") LocalDateTime lastUsedAt,
                                  @Param("staleBefore") LocalDateTime staleBefore);

}

package com.jycloud.service.mcp.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.mcp.dto.McpApiKeyCreateDTO;
import com.jycloud.api.mcp.dto.McpApiKeyQueryDTO;
import com.jycloud.api.mcp.dto.McpApiKeyUpdateDTO;
import com.jycloud.api.mcp.entity.McpUserApiKey;
import com.jycloud.api.mcp.vo.McpUserApiKeySecretVo;
import com.jycloud.api.mcp.vo.McpApiKeyIdentityVO;

import java.time.LocalDateTime;

/**
 * <p>
 * MCP 用户 API Key 服务类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
public interface McpUserApiKeyService extends IService<McpUserApiKey> {

    /**
     * 条件分页查询 API Key
     *
     * @param query    查询条件
     * @return 分页结果
     */
    IPage<McpUserApiKey> pageByCondition(McpApiKeyQueryDTO query);

    McpUserApiKey getByApiKey(String apiKey);

    /**
     * 创建 API Key
     *
     * @param dto      创建请求
     * @return 创建结果
     */
    McpUserApiKeySecretVo createApiKey(McpApiKeyCreateDTO dto);

    /**
     * 更新 API Key
     *
     * @param id       主键
     * @param dto      更新请求
     */
    void updateKey(Long id, McpApiKeyUpdateDTO dto);


    /**
     * 查看 API Key 明文
     *
     * @param id       主键
     * @return API Key 明文及展示信息
     */
    McpUserApiKeySecretVo revealApiKey(Long id);

    /**
     * 设置 API Key 有效期
     *
     * @param id        主键
     * @param expiresAt 新过期时间，为空表示长期有效
     */
    void renew(Long id, LocalDateTime expiresAt);

    /**
     * 删除 API Key
     *
     * @param id       主键
     */
    void deleteApiKey(Long id);

    /**
     * 根据原始 API Key 校验
     *
     * @param apiKey 原始 API Key
     * @return 有效身份，无效时返回 null
     */
    McpApiKeyIdentityVO verify(String apiKey);


}

package com.jycloud.web.mcp.handler;

import com.jycloud.api.mcp.constant.McpApiConstant;
import com.jycloud.tool.common.constant.HeaderConstant;
import com.jycloud.tool.common.constant.TokenConstant;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.common.util.JWTUtil;
import com.jycloud.web.mcp.runtime.McpRequestContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

/**
 * 从网关换发的平台 JWT 中建立 MCP 请求用户上下文。
 */
@Component
public class TokenHandler implements AsyncHandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String apiKeyIdHeader = request.getHeader(McpApiConstant.API_KEY_ID_HEADER);
        Long apiKeyId = StringUtils.isNumeric(apiKeyIdHeader) ? Long.valueOf(apiKeyIdHeader) : null;
        McpRequestContext.set(apiKeyId,
                request.getHeader(McpApiConstant.CLIENT_HEADER),
                request.getHeader("User-Agent"));
        String headerToken = request.getHeader(TokenConstant.TOKEN);
        if (StringUtils.isNotBlank(headerToken)) {
            String token = JWTUtil.decryptToken(headerToken);
            String userId = JWTUtil.getUserId(token);
            if (StringUtils.isBlank(userId)) {
                throw new SysException("无法解析出有效的用户信息");
            }
            LoginVal user = new LoginVal();
            user.setToken(headerToken);
            user.setTenantId(JWTUtil.getTenantId(token));
            user.setUserId(userId);
            user.setUserName(JWTUtil.getUsername(token));
            user.setClientId(JWTUtil.getHeader(HeaderConstant.CLIENT_ID));
            user.setProjectId(JWTUtil.getHeader(HeaderConstant.PROJECT_ID));
            user.setTraceId(JWTUtil.getHeader(HeaderConstant.TRACE_ID));
            UserContext.set(user);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
        McpRequestContext.clear();
    }
}

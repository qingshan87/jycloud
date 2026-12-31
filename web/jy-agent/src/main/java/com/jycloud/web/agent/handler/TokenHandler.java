package com.jycloud.web.agent.handler;

import com.jycloud.tool.common.constant.HeaderConstant;
import com.jycloud.tool.common.constant.TokenConstant;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.common.util.JWTUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

/**
 * Agent 服务登录上下文拦截器。
 *
 * <p>在 Controller 前解析 JWT 并写入 tenantId/userId/clientId，在请求完成后
 * 清理线程变量。异步线程必须复制或显式恢复 LoginVal，不能依赖请求线程。</p>
 */
@Component
public class TokenHandler implements AsyncHandlerInterceptor {

    /**
     * 校验 Token 并恢复当前请求登录上下文。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        UserContext.clear();
        String headerToken = request.getHeader(TokenConstant.TOKEN);
        if (StringUtils.isNotBlank(headerToken)) {
            String token = JWTUtil.decryptToken(request.getHeader(TokenConstant.TOKEN));
            String tenantId = JWTUtil.getTenantId(token);
            String userId = JWTUtil.getUserId(token);
            String userName = JWTUtil.getUsername(token);
            String clientId = JWTUtil.getHeader(HeaderConstant.CLIENT_ID);
            String projectId = JWTUtil.getHeader(HeaderConstant.PROJECT_ID);
            String traceId = JWTUtil.getHeader(HeaderConstant.TRACE_ID);
            if (StringUtils.isBlank(userId)) {
                throw new SysException("无法解析出有效的用户信息");
            } else {
                LoginVal user = new LoginVal();
                user.setToken(headerToken);//原Token
                user.setTenantId(tenantId);
                user.setUserId(userId);
                user.setUserName(userName);
                user.setClientId(clientId);
                user.setProjectId(projectId);
                user.setTraceId(traceId);

                UserContext.set(user);
            }
        }
        return AsyncHandlerInterceptor.super.preHandle(request, response, handler);
    }

    /**
     * 请求完成后清理线程上下文，防止线程池中的身份串用。
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserContext.clear();
    }

    /**
     * 异步请求完成后清理线程上下文，防止线程池中的身份串用。
     *
     * @param request
     * @param response
     * @param handler
     * @throws Exception
     */
    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        UserContext.clear();
    }

}

package com.jycloud.api.user.client;

import com.jycloud.api.user.vo.UserVO;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

/**
 * 用户信息服务客户端。
 */
@Tag(name = "[Client内部接口]-用户信息服务客户端", description = "供业务系统按用户 ID 直接查询用户信息")
@HttpExchange(url = IUserClient.API_PREFIX, accept = "application/json")
public interface IUserClient {

    String API_PREFIX = ServiceConstant.CLIENT_PATH_PREFIX + "/user-authority";

    @Operation(summary = "根据用户ID查询用户")
    @GetExchange("/by/userId")
    ServerResponse<UserVO> getUserById(@RequestParam("userId") String userId);

    @Operation(summary = "根据用户ID集合批量查询用户")
    @GetExchange("/by/userIds")
    ServerResponse<List<UserVO>> getUsersByIds(@RequestParam("userIds") List<String> userIds);
}

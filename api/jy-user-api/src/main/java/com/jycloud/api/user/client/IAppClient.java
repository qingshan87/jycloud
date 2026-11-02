package com.jycloud.api.user.client;

import com.jycloud.api.user.vo.ClientNameVO;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

/**
 * 用户中心应用信息服务客户端。
 */
@Tag(name = "[Client内部接口]-应用信息服务客户端", description = "供业务系统根据应用 ID 获取展示信息")
@HttpExchange(url = IAppClient.API_PREFIX, accept = "application/json")
public interface IAppClient {

    String API_PREFIX = ServiceConstant.CLIENT_PATH_PREFIX + "/app";

    @Operation(summary = "根据应用ID获取应用展示信息")
    @GetExchange("/by/clientId")
    ServerResponse<ClientNameVO> getClientByClientId(
            @RequestParam("clientId") String clientId);

    @Operation(summary = "批量获取应用展示信息")
    @GetExchange("/list")
    ServerResponse<List<ClientNameVO>> getClientsByIds(
            @RequestParam("clientIds") List<String> clientIds);
}

package com.jycloud.web.user.client;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.entity.Client;
import com.jycloud.api.user.vo.ClientNameVO;
import com.jycloud.service.user.service.ClientService;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户中心应用信息内部接口。
 */
@RestController
@RequiredArgsConstructor
public class AppClientController implements IAppClient {

    private static final int MAX_BATCH_SIZE = 200;

    private final ClientService clientService;

    @Override
    public ServerResponse<ClientNameVO> getClientByClientId(String clientId) {
        if (StringUtils.isBlank(clientId)) {
            return ServerResponse.errorMsg("clientId 不能为空");
        }
        Client client = clientService.getOne(new LambdaQueryWrapper<Client>()
                .eq(Client::getClientId, clientId.trim())
                .last("LIMIT 1"));
        return client == null
                ? ServerResponse.successData(null)
                : ServerResponse.successData(toClientName(client));
    }

    @Override
    public ServerResponse<List<ClientNameVO>> getClientsByIds(List<String> clientIds) {
        if (clientIds == null || clientIds.isEmpty()) {
            return ServerResponse.successData(List.of());
        }
        List<String> ids = clientIds.stream()
                .filter(StringUtils::isNotBlank)
                .map(String::trim)
                .distinct()
                .toList();
        if (ids.size() > MAX_BATCH_SIZE) {
            return ServerResponse.errorMsg("单次最多查询 " + MAX_BATCH_SIZE + " 个应用");
        }
        if (ids.isEmpty()) {
            return ServerResponse.successData(List.of());
        }
        List<ClientNameVO> clients = clientService.list(new LambdaQueryWrapper<Client>()
                        .in(Client::getClientId, ids))
                .stream()
                .map(this::toClientName)
                .toList();
        return ServerResponse.successData(clients);
    }

    private ClientNameVO toClientName(Client client) {
        ClientNameVO vo = new ClientNameVO();
        vo.setClientId(client.getClientId());
        vo.setClientName(client.getAppName());
        return vo;
    }
}

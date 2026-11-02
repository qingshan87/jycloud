package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.vo.ClientNameVO;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 应用查询失败兜底：字段翻译属于展示辅助能力，不阻断业务主流程。
 */
@Slf4j
@RequiredArgsConstructor
public class AppClientFallback implements IAppClient {

    private final IAppClient delegate;

    @Override
    public ServerResponse<ClientNameVO> getClientByClientId(String clientId) {
        try {
            return delegate.getClientByClientId(clientId);
        } catch (Exception e) {
            log.error("根据应用 ID 查询应用展示信息失败, clientId={}", clientId, e);
            return null;
        }
    }

    @Override
    public ServerResponse<List<ClientNameVO>> getClientsByIds(List<String> clientIds) {
        try {
            return delegate.getClientsByIds(clientIds);
        } catch (Exception e) {
            log.error("批量查询应用展示信息失败, clientIds={}", clientIds, e);
            return ServerResponse.successData(List.of());
        }
    }
}

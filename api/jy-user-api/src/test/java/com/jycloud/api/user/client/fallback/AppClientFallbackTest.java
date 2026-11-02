package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.vo.ClientNameVO;
import com.jycloud.tool.common.api.ServerResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppClientFallbackTest {

    @Test
    void shouldReturnEmptyResultWhenAppQueryFails() {
        IAppClient delegate = mock(IAppClient.class);
        when(delegate.getClientsByIds(anyList())).thenThrow(new IllegalStateException("unavailable"));

        ServerResponse<List<ClientNameVO>> result =
                new AppClientFallback(delegate).getClientsByIds(List.of("app1"));

        assertTrue(ServerResponse.isSuccess(result));
        assertTrue(result.getData().isEmpty());
    }
}

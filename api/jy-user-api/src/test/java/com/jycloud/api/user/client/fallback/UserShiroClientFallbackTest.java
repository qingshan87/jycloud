package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IUserShiroClient;
import com.jycloud.tool.common.api.ServerResponse;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserShiroClientFallbackTest {

    @Test
    void shouldFailClosedWhenAuthorityServiceIsUnavailable() {
        IUserShiroClient delegate = mock(IUserShiroClient.class);
        when(delegate.getPermissions("1", "000001"))
                .thenThrow(new IllegalStateException("unavailable"));

        ServerResponse<Set<String>> result =
                new UserShiroClientFallback(delegate).getPermissions("1", "000001");

        assertTrue(ServerResponse.isSuccess(result));
        assertTrue(result.getData().isEmpty());
    }
}

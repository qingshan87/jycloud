package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.tool.common.api.ServerResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserClientFallbackTest {

    @Test
    void shouldReturnFailureWhenUserServiceIsUnavailable() {
        IUserClient delegate = mock(IUserClient.class);
        when(delegate.getUserById("1"))
                .thenThrow(new IllegalStateException("unavailable"));

        ServerResponse<UserVO> result =
                new UserClientFallback(delegate).getUserById("1");

        assertFalse(ServerResponse.isSuccess(result));
        assertNull(result.getData());
    }
}

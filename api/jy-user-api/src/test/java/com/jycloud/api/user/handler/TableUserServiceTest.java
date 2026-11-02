package com.jycloud.api.user.handler;

import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import lombok.Data;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TableUserServiceTest {

    private static final String TENANT_ID = "000001";

    @Mock
    private IUserClient userClient;

    private TableUserService service;

    @BeforeEach
    void setUp() {
        LoginVal login = new LoginVal();
        login.setTenantId(TENANT_ID);
        UserContext.set(login);
        service = new TableUserService(userClient);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldFillCreateAndUpdateUser() throws Exception {
        UserVO creator = user(10L, "creator");
        UserVO updater = user(11L, "updater");
        when(userClient.getUsersByIds(List.of("10", "11")))
                .thenReturn(ServerResponse.successData(List.of(creator, updater)));
        AuditRow row = new AuditRow(10L, 11L);

        service.handleUser(row);

        assertEquals(creator, row.getCreateUser());
        assertEquals(updater, row.getUpdateUser());
        verify(userClient).getUsersByIds(List.of("10", "11"));
    }

    private UserVO user(Long userId, String username) {
        UserVO user = new UserVO();
        user.setUserId(userId);
        user.setUsername(username);
        return user;
    }

    @Data
    static class AuditRow {
        private Long createUid;
        private Long updateUid;
        private UserVO createUser;
        private UserVO updateUser;

        AuditRow(Long createUid, Long updateUid) {
            this.createUid = createUid;
            this.updateUid = updateUid;
        }
    }
}

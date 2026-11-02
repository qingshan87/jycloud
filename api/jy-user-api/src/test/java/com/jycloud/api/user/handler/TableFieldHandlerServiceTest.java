package com.jycloud.api.user.handler;

import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.impl.UserNameHandlerImpl;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TableFieldHandlerServiceTest {

    private static final String TENANT_ID = "000001";

    @Mock
    private IUserClient userClient;

    private TableFieldHandlerService service;

    @BeforeEach
    void setUp() {
        LoginVal login = new LoginVal();
        login.setTenantId(TENANT_ID);
        UserContext.set(login);
        service = new TableFieldHandlerService(List.of(new UserNameHandlerImpl(userClient)));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldTranslateUserIdsAndReuseBatchLookup() throws Exception {
        when(userClient.getUsersByIds(List.of("1", "2")))
                .thenReturn(ServerResponse.successData(List.of(
                        user(1L, "zhangsan", "张三"),
                        user(2L, "lisi", null))));
        TableFieldMapDto mapping = new TableFieldMapDto();
        mapping.setColumn("user");
        mapping.setFieldMap(Map.of("userId", "userName"));
        List<DisplayRow> rows = List.of(
                new DisplayRow(1L),
                new DisplayRow(1L),
                new DisplayRow(2L),
                new DisplayRow(null));

        service.handleData(rows, mapping);

        assertEquals("张三", rows.get(0).getUserName());
        assertEquals("张三", rows.get(1).getUserName());
        assertEquals("lisi", rows.get(2).getUserName());
        assertEquals(null, rows.get(3).getUserName());
        verify(userClient).getUsersByIds(List.of("1", "2"));
    }

    private UserVO user(Long userId, String username, String realname) {
        UserVO user = new UserVO();
        user.setUserId(userId);
        user.setUsername(username);
        user.setRealname(realname);
        return user;
    }

    @Data
    static class DisplayRow {
        private Long userId;
        private String userName;

        DisplayRow(Long userId) {
            this.userId = userId;
        }
    }
}

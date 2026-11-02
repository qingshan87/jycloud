package com.jycloud.api.user.handler;

import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.impl.ClientNameHandlerImpl;
import com.jycloud.api.user.vo.ClientNameVO;
import com.jycloud.tool.common.api.ServerResponse;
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
class ClientNameHandlerImplTest {

    @Mock
    private IAppClient appClient;

    @Test
    void shouldTranslateClientIds() throws Exception {
        when(appClient.getClientsByIds(List.of("app1", "app2")))
                .thenReturn(ServerResponse.successData(List.of(
                        client("app1", "应用一"),
                        client("app2", "应用二"))));
        TableFieldHandlerService service = new TableFieldHandlerService(
                List.of(new ClientNameHandlerImpl(appClient)));
        List<ClientRow> rows = List.of(new ClientRow("app1"), new ClientRow("app2"));

        service.handleData(rows, "client");

        assertEquals("应用一", rows.get(0).getClientName());
        assertEquals("应用二", rows.get(1).getClientName());
        verify(appClient).getClientsByIds(List.of("app1", "app2"));
    }

    private ClientNameVO client(String clientId, String clientName) {
        ClientNameVO client = new ClientNameVO();
        client.setClientId(clientId);
        client.setClientName(clientName);
        return client;
    }

    static class ClientRow {
        private final String clientId;
        private String clientName;

        ClientRow(String clientId) {
            this.clientId = clientId;
        }

        String getClientId() {
            return clientId;
        }

        String getClientName() {
            return clientName;
        }
    }
}

package com.jycloud.api.user.client;

import com.jycloud.api.user.vo.ClientNameVO;
import com.jycloud.tool.common.api.ServerResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class IAppClientTest {

    @Test
    void shouldCallIndependentAppBatchEndpoint() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://jy-user");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        IAppClient client = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(IAppClient.class);

        server.expect(requestTo(
                        "http://jy-user/client/app/list?clientIds=app1&clientIds=app2"))
                .andRespond(withSuccess(
                        """
                        {"code":200,"msg":"success","data":[
                          {"clientId":"app1","clientName":"应用一"},
                          {"clientId":"app2","clientName":"应用二"}
                        ]}
                        """,
                        MediaType.APPLICATION_JSON));

        ServerResponse<List<ClientNameVO>> response =
                client.getClientsByIds(List.of("app1", "app2"));

        assertTrue(ServerResponse.isSuccess(response));
        assertEquals("应用一", response.getData().getFirst().getClientName());
        server.verify();
    }
}

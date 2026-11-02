package com.jycloud.api.user.client;

import com.jycloud.api.user.vo.UserVO;
import com.jycloud.tool.common.api.ServerResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.util.Set;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class UserClientsTest {

    @Test
    void shouldCallHttpExchangeEndpoint() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://jy-user");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        IUserShiroClient client = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(IUserShiroClient.class);

        server.expect(requestTo("http://jy-user/client/user-authority/roles?userId=1&tenantId=000000"))
                .andRespond(withSuccess(
                        "{\"code\":200,\"msg\":\"success\",\"data\":[\"admin\"]}",
                        MediaType.APPLICATION_JSON));

        ServerResponse<Set<String>> response = client.getRoles("1", "000000");

        assertTrue(ServerResponse.isSuccess(response));
        assertEquals(Set.of("admin"), response.getData());
        server.verify();
    }

    @Test
    void shouldCallTenantUserEndpoint() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://jy-user");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        IUserClient client = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(IUserClient.class);

        server.expect(requestTo("http://jy-user/client/user-authority/by/userId?userId=1"))
                .andRespond(withSuccess(
                        "{\"code\":200,\"msg\":\"success\",\"data\":{\"userId\":\"1\",\"username\":\"admin\"}}",
                        MediaType.APPLICATION_JSON));

        ServerResponse<UserVO> response = client.getUserById("1");

        assertTrue(ServerResponse.isSuccess(response));
        assertEquals("admin", response.getData().getUsername());
        server.verify();
    }

    @Test
    void shouldCallTenantUsersBatchEndpoint() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://jy-user");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        IUserClient client = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(IUserClient.class);

        server.expect(requestTo(
                        "http://jy-user/client/user-authority/by/userIds?userIds=1&userIds=2"))
                .andRespond(withSuccess(
                        """
                        {"code":200,"msg":"success","data":[
                          {"userId":"1","username":"admin","realname":"管理员"},
                          {"userId":"2","username":"user"}
                        ]}
                        """,
                        MediaType.APPLICATION_JSON));

        ServerResponse<List<UserVO>> response = client.getUsersByIds(List.of("1", "2"));

        assertTrue(ServerResponse.isSuccess(response));
        assertEquals(2, response.getData().size());
        assertEquals("管理员", response.getData().getFirst().getRealname());
        server.verify();
    }

}

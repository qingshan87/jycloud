package com.jycloud.web.mcp.catalog;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.mcp.vo.McpServiceOperationVO;
import com.jycloud.api.mcp.vo.McpToolDraftVO;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class McpServiceApiCatalogTest {

    private static final String OPENAPI = """
            {
              "openapi":"3.0.1",
              "paths":{
                "/system/user/{userId}":{
                  "get":{
                    "operationId":"UserController_getByKeyword",
                    "summary":"查询用户",
                    "description":"按用户ID查询用户详情",
                    "parameters":[
                      {"name":"userId","in":"path","required":true,"schema":{"type":"integer","description":"用户ID"}},
                      {"name":"withRoles","in":"query","schema":{"type":"boolean"}}
                    ],
                    "responses":{
                      "200":{
                        "description":"查询成功时返回用户信息",
                        "content":{
                          "*/*":{
                            "schema":{"$ref":"#/components/schemas/ServerResponseListUser"}
                          }
                        }
                      }
                    }
                  }
                }
              },
              "components":{
                "schemas":{
                  "ServerResponseListUser":{
                    "type":"object",
                    "properties":{
                      "code":{"type":"integer"},
                      "msg":{"type":"string"},
                      "data":{
                        "type":"array",
                        "items":{"$ref":"#/components/schemas/UserVO"}
                      }
                    }
                  },
                  "UserVO":{
                    "type":"object",
                    "properties":{
                      "userId":{"type":"integer","title":"用户ID","description":"用户唯一标识"},
                      "username":{"type":"string","title":"用户名","description":"用户登录账号"}
                    }
                  }
                }
              }
            }
            """;

    @Test
    void shouldListOperationsFromOpenApi() {
        McpServiceApiCatalog catalog = catalog();
        JSONObject document = catalog.parseDocument(OPENAPI);

        List<McpServiceOperationVO> operations = catalog.parseOperations("jy-user", document);

        assertEquals(1, operations.size());
        assertEquals("GET", operations.get(0).getHttpMethod());
        assertEquals("/system/user/{userId}", operations.get(0).getPath());
        assertEquals("UserController_getByKeyword", operations.get(0).getOperationId());
    }

    @Test
    void shouldBuildEditableToolDraftFromOperation() {
        McpServiceApiCatalog catalog = catalog();
        JSONObject document = catalog.parseDocument(OPENAPI);

        McpToolDraftVO draft = catalog.buildDraftFromDocument(
                "jy-user", "GET", "/system/user/{userId}", document);

        assertEquals("jy_user_get_by_keyword", draft.getToolCode());
        assertEquals("jy-user", draft.getTargetService());
        assertEquals("/system/user/{userId}", draft.getUrlTemplate());
        assertEquals(0, draft.getStatus());
        assertEquals(2, draft.getParamFields().size());
        assertEquals("path", draft.getParamFields().get(0).getPosition());
        assertEquals("integer", draft.getParamFields().get(0).getValueType());
        assertEquals("用户ID", draft.getParamFields().get(0).getDescription());
        assertEquals("查询参数：withRoles", draft.getParamFields().get(1).getDescription());
        assertNotNull(draft.getResponseSpec());
        assertEquals("code", draft.getResponseSpec().getSuccessField());
        assertEquals("data", draft.getResponseSpec().getUnwrapPath());
        assertEquals("查询成功时返回用户信息", draft.getResponseSpec().getNotes());
        assertTrue(draft.getResponseSpec().getFields().stream()
                .anyMatch(field -> "username".equals(field.getFieldEn())
                        && "用户登录账号".equals(field.getDescription())));
    }

    private McpServiceApiCatalog catalog() {
        return new McpServiceApiCatalog(RestClient.builder(), mock(DiscoveryClient.class));
    }
}

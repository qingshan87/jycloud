package com.jycloud.web.mcp.controller;

import com.jycloud.api.mcp.dto.McpApiKeyVerifyDTO;
import com.jycloud.api.mcp.vo.McpApiKeyIdentityVO;
import com.jycloud.service.mcp.service.McpUserApiKeyService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 仅供网关访问的 MCP 内部接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.CLIENT_PATH_PREFIX + "/mcp-api-key")
@Tag(name = "[系统接口]-MCP内部认证", description = "仅供网关调用的MCP API Key认证接口")
public class McpInternalController {

    private final McpUserApiKeyService mcpUserApiKeyService;

    @Operation(summary = "校验MCP API Key")
    @GetMapping("/verify")
    public ResponseEntity<ServerResponse<McpApiKeyIdentityVO>> verify(@RequestParam("apiKey") String apiKey) {
        McpApiKeyIdentityVO identity = mcpUserApiKeyService.verify(apiKey);
        if (identity == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ServerResponse.errorCodeMsg(HttpStatus.UNAUTHORIZED.value(), "API Key 无效或已失效"));
        }
        return ResponseEntity.ok(ServerResponse.successData(identity));
    }
}

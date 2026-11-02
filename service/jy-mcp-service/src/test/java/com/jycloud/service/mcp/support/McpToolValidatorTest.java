package com.jycloud.service.mcp.support;

import com.jycloud.api.mcp.dto.McpToolSaveDTO;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class McpToolValidatorTest {

    @Test
    void shouldAcceptValidInternalTool() {
        McpToolSaveDTO dto = validTool();

        McpToolValidator.validate(dto);

        assertEquals("GET", dto.getHttpMethod());
        assertEquals((byte) 1, dto.getStatus());
    }

    @Test
    void shouldRejectInvalidToolCode() {
        McpToolSaveDTO dto = validTool();
        dto.setToolCode("Bad-Tool");

        assertThrows(SysException.class, () -> McpToolValidator.validate(dto));
    }

    @Test
    void shouldRejectInvalidParamFieldTree() {
        McpToolSaveDTO dto = validTool();
        ParamField field = new ParamField();
        field.setFieldType("map");
        dto.setParamFields(List.of(field));

        assertThrows(SysException.class, () -> McpToolValidator.validate(dto));
    }

    private McpToolSaveDTO validTool() {
        McpToolSaveDTO dto = new McpToolSaveDTO();
        dto.setToolCode("user_query");
        dto.setToolName("查询用户");
        dto.setDescription("按用户ID查询");
        dto.setClientId("1111");
        dto.setTargetType((byte) 1);
        dto.setTargetService("jy-user");
        dto.setHttpMethod("get");
        dto.setUrlTemplate("/system/user/{userId}");
        dto.setAuthType((byte) 1);
        ParamField userId = new ParamField();
        userId.setFieldEn("userId");
        userId.setFieldType("field");
        userId.setValueType("integer");
        userId.setPosition("path");
        userId.setRequired((byte) 1);
        dto.setParamFields(List.of(userId));
        dto.setStatus((byte) 1);
        return dto;
    }
}

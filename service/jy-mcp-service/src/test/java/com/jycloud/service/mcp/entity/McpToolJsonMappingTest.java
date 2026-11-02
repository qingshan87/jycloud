package com.jycloud.service.mcp.entity;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.Fastjson2TypeHandler;
import com.jycloud.api.mcp.dto.McpToolSaveDTO;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class McpToolJsonMappingTest {

    @Test
    void shouldMapJsonColumnsAsStructuredEntities() {
        TableInfo tableInfo = TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), McpTool.class);
        Map<String, TableFieldInfo> fields = tableInfo.getFieldList().stream()
                .collect(Collectors.toMap(TableFieldInfo::getProperty, Function.identity()));

        assertEquals(Fastjson2TypeHandler.class, fields.get("paramFields").getTypeHandler());
        assertEquals(Fastjson2TypeHandler.class, fields.get("upstreamConfig").getTypeHandler());
        assertEquals(Fastjson2TypeHandler.class, fields.get("responseSpec").getTypeHandler());
        assertEquals(List.class, fields.get("paramFields").getPropertyType());
        assertEquals(UpstreamConfig.class, fields.get("upstreamConfig").getPropertyType());
        assertEquals(ResponseSpec.class, fields.get("responseSpec").getPropertyType());
    }

    @Test
    void shouldRoundTripJsonConfigAsEntities() {
        UpstreamConfig config = JSON.parseObject("""
                {"headers":{"X-Api-Key":"${EXT_API_KEY}"},"fixedQuery":{"version":"2"},"timeoutMs":5000}
                """, UpstreamConfig.class);
        ParamField field = JSON.parseObject("""
                {"fieldEn":"userId","fieldType":"field","valueType":"integer","required":1,"position":"path"}
                """, ParamField.class);

        assertEquals("${EXT_API_KEY}", config.getHeaders().get("X-Api-Key"));
        assertEquals("2", config.getFixedQuery().get("version"));
        assertEquals("userId", field.getFieldEn());
        assertEquals((byte) 1, field.getRequired());
        assertEquals("userId", JSON.parseObject(JSON.toJSONString(field), ParamField.class).getFieldEn());
    }

    @Test
    void shouldStrictlyDeserializeStructuredConfigFields() {
        McpToolSaveDTO dto = JSON.parseObject("""
                {
                  "paramFields":[{"fieldEn":"userId","fieldType":"field","valueType":"integer"}],
                  "upstreamConfig":{"headers":{"X-Api-Key":"${EXT_API_KEY}"}},
                  "responseSpec":{"successField":"code","successValue":200}
                }
                """, McpToolSaveDTO.class);

        assertEquals("userId", dto.getParamFields().get(0).getFieldEn());
        assertEquals("${EXT_API_KEY}", dto.getUpstreamConfig().getHeaders().get("X-Api-Key"));
        assertEquals("code", dto.getResponseSpec().getSuccessField());

        assertThrows(RuntimeException.class, () -> JSON.parseObject(
                "{\"paramFields\":\"[]\"}", McpToolSaveDTO.class));
        assertThrows(RuntimeException.class, () -> JSON.parseObject(
                "{\"upstreamConfig\":{\"heders\":{}}}", McpToolSaveDTO.class));
    }
}

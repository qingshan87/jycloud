package com.jycloud.service.mcp.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.mcp.dto.McpToolQueryDTO;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.service.mcp.repository.mapper.McpToolMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class McpToolServiceImplTest {

    @Mock
    private McpToolMapper mapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private McpToolServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), McpTool.class);
        service = new McpToolServiceImpl(eventPublisher);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
    }

    @Test
    void shouldBuildPageConditionsFromQueryEntity() {
        McpToolQueryDTO query = new McpToolQueryDTO();
        query.setToolCode("user");
        query.setHttpMethod("get");
        query.setStatus((byte) 1);
        query.setKeyword("query");
        when(mapper.selectPage(any(Page.class), any())).thenReturn(new Page<>(1, 10));

        service.pageByCondition(query);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<McpTool>> wrapperCaptor =
                ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(mapper).selectPage(any(Page.class), wrapperCaptor.capture());
        LambdaQueryWrapper<McpTool> wrapper = wrapperCaptor.getValue();

        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("tool_name"));
        assertEquals("GET", query.getHttpMethod());

        McpTool entity = wrapper.getEntity();
        assertEquals("user", entity.getToolCode());
        assertEquals("GET", entity.getHttpMethod());
        assertEquals((byte) 1, entity.getStatus());

        Collection<Object> values = wrapper.getParamNameValuePairs().values();
        assertTrue(values.contains("%query%"));
    }
}

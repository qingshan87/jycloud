package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 运行审计 Mapper SQL 解析测试。
 */
class AgentRunMapperXmlTest {

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new MybatisConfiguration();
        parse("mapper/AgentRunMapper.xml");
        parse("mapper/AgentToolCallMapper.xml");
    }

    private void parse(String resource) throws Exception {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertThat(input).isNotNull();
            XMLMapperBuilder builder = new XMLMapperBuilder(
                    input, configuration, resource, configuration.getSqlFragments());
            builder.parse();
        }
    }

    @Test
    void shouldRenderAuditPageAndSummaryFilters() {
        AgentRunAuditQueryDTO query = new AgentRunAuditQueryDTO();
        query.setKeyword("销售");
        query.setStatus(1);

        String pageSql = boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentRunMapper.selectAuditPage",
                Map.of("query", query));
        String summarySql = boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentRunMapper.selectAuditSummary",
                Map.of("query", query));

        assertThat(pageSql)
                .contains("LEFT JOIN t_agent_version", "r.status = ?", "r.request_id LIKE");
        assertThat(summarySql)
                .contains("SUM(COALESCE(r.input_tokens, 0))", "AS total_tokens");
    }

    @Test
    void shouldRenderAuditDetailByRunId() {
        String sql = boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentRunMapper.selectAuditDetail",
                Map.of("runId", 5001L));

        assertThat(sql).contains("r.id = ?", "r.delete_flag = 0");
    }

    @Test
    void shouldRenderOverviewMetricsAndToolAggregation() {
        AgentRunAuditQueryDTO query = new AgentRunAuditQueryDTO();
        query.setGranularity("hour");
        query.setStartTime(java.time.LocalDateTime.now().minusHours(6));
        query.setEndTime(java.time.LocalDateTime.now());
        Map<String, Object> parameters = Map.of("query", query);

        assertThat(boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentRunMapper.selectAuditErrorMetrics",
                parameters)).contains("r.status IN (2, 4)", "GROUP BY");
        assertThat(boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentRunMapper.selectAuditTrendMetrics",
                parameters)).contains("DATE_FORMAT(r.started_at, '%Y-%m-%d %H:00')",
                "GROUP BY time_bucket");
        assertThat(boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentToolCallMapper.selectAuditToolMetrics",
                parameters)).contains("INNER JOIN t_agent_run", "t.status IN (4, 5, 7)");
    }

    private String boundSql(String statementId, Map<String, Object> parameters) {
        MappedStatement statement = configuration.getMappedStatement(statementId);
        BoundSql boundSql = statement.getBoundSql(parameters);
        return boundSql.getSql();
    }
}

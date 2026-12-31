package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.jycloud.api.agent.dto.AgentOperationsQueryDTO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 运营概览聚合 SQL 解析测试。
 */
class AgentOperationsMapperXmlTest {

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new MybatisConfiguration();
        String resource = "mapper/AgentOperationsMapper.xml";
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertThat(input).isNotNull();
            XMLMapperBuilder builder = new XMLMapperBuilder(
                    input, configuration, resource, configuration.getSqlFragments());
            builder.parse();
        }
    }

    @Test
    void shouldRenderOperationAggregationQueries() {
        AgentOperationsQueryDTO query = new AgentOperationsQueryDTO();
        query.setStartTime(LocalDateTime.now().minusDays(7));
        query.setEndTime(LocalDateTime.now());
        query.setGranularity("day");
        Map<String, Object> parameters = Map.of("query", query);

        assertThat(boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentOperationsMapper.selectRunSummary",
                parameters)).contains("COUNT(DISTINCT user_id)", "COUNT(DISTINCT session_id)");
        assertThat(boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentOperationsMapper.selectTrends",
                parameters)).contains("DATE_FORMAT(started_at, '%Y-%m-%d')", "GROUP BY time_bucket");
        assertThat(boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentOperationsMapper.selectAgentRanking",
                parameters)).contains("COUNT(DISTINCT r.user_id)", "ORDER BY run_count DESC");
        assertThat(boundSql(
                "com.jycloud.service.agent.repository.mapper.AgentOperationsMapper.selectToolRanking",
                parameters)).contains("INNER JOIN t_agent_run", "ORDER BY call_count DESC");
    }

    private String boundSql(String statementId, Map<String, Object> parameters) {
        MappedStatement statement = configuration.getMappedStatement(statementId);
        return statement.getBoundSql(parameters).getSql();
    }
}

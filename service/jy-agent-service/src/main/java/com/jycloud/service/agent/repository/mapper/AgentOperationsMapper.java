package com.jycloud.service.agent.repository.mapper;

import com.jycloud.api.agent.dto.AgentOperationsQueryDTO;
import com.jycloud.api.agent.vo.AgentOperationsAgentMetricVO;
import com.jycloud.api.agent.vo.AgentOperationsModelMetricVO;
import com.jycloud.api.agent.vo.AgentOperationsSummaryVO;
import com.jycloud.api.agent.vo.AgentOperationsTrendVO;
import com.jycloud.api.agent.vo.AgentToolAuditMetricVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 智能体运营概览聚合查询。
 */
@Mapper
public interface AgentOperationsMapper {

    /**
     * 统计当前租户 Agent 状态和访问范围数量。
     */
    AgentOperationsSummaryVO selectAgentCounts();

    /**
     * 统计时间范围内运行、用户、会话、Token 和成功率数据。
     */
    AgentOperationsSummaryVO selectRunSummary(
            @Param("query") AgentOperationsQueryDTO query);

    /**
     * 查询会话和运行的按小时/天趋势。
     */
    List<AgentOperationsTrendVO> selectTrends(
            @Param("query") AgentOperationsQueryDTO query);

    /**
     * 查询 Agent 使用排行。
     */
    List<AgentOperationsAgentMetricVO> selectAgentRanking(
            @Param("query") AgentOperationsQueryDTO query);

    /**
     * 查询模型 Token 和运行排行。
     */
    List<AgentOperationsModelMetricVO> selectModelRanking(
            @Param("query") AgentOperationsQueryDTO query);

    /**
     * 查询工具调用排行。
     */
    List<AgentToolAuditMetricVO> selectToolRanking(
            @Param("query") AgentOperationsQueryDTO query);
}

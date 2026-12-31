package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.entity.AgentRun;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.agent.vo.AgentRunAuditDetailVO;
import com.jycloud.api.agent.vo.AgentRunAgentMetricVO;
import com.jycloud.api.agent.vo.AgentRunErrorMetricVO;
import com.jycloud.api.agent.vo.AgentRunModelMetricVO;
import com.jycloud.api.agent.vo.AgentRunAuditPageVO;
import com.jycloud.api.agent.vo.AgentRunAuditSummaryVO;
import com.jycloud.api.agent.vo.AgentRunTrendMetricVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Agent运行记录 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-11-10
 */
@Mapper
public interface AgentRunMapper extends BaseMapper<AgentRun> {

    /**
     * 分页查询 Run 审计明细，并关联会话、Agent 版本和模型配置快照。
     */
    IPage<AgentRunAuditPageVO> selectAuditPage(
            Page<AgentRunAuditPageVO> page,
            @Param("query") AgentRunAuditQueryDTO query);

    /**
     * 查询单次 Run 审计详情。
     */
    AgentRunAuditDetailVO selectAuditDetail(@Param("runId") Long runId);

    /**
     * 汇总运行状态、Token、平均耗时。
     */
    AgentRunAuditSummaryVO selectAuditSummary(
            @Param("query") AgentRunAuditQueryDTO query);

    /**
     * 按脱敏错误码聚合失败和中断运行。
     */
    List<AgentRunErrorMetricVO> selectAuditErrorMetrics(
            @Param("query") AgentRunAuditQueryDTO query);

    /**
     * 按 Agent 聚合运行量、异常、Token 和平均耗时。
     */
    List<AgentRunAgentMetricVO> selectAuditAgentMetrics(
            @Param("query") AgentRunAuditQueryDTO query);

    /**
     * 按模型配置和模型名称聚合运行指标。
     */
    List<AgentRunModelMetricVO> selectAuditModelMetrics(
            @Param("query") AgentRunAuditQueryDTO query);

    /**
     * 按小时或天聚合运行、异常和 Token 趋势。
     */
    List<AgentRunTrendMetricVO> selectAuditTrendMetrics(
            @Param("query") AgentRunAuditQueryDTO query);
}

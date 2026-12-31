package com.jycloud.service.agent.service;

import com.jycloud.api.agent.dto.AgentOperationsQueryDTO;
import com.jycloud.api.agent.vo.AgentOperationsOverviewVO;

/**
 * 智能体运营概览服务。
 */
public interface AgentOperationsService {

    /**
     * 查询当前租户的 Agent 使用、运行、模型和工具聚合数据。
     *
     * @param query 最近天数
     * @return 运营概览
     */
    AgentOperationsOverviewVO getOverview(AgentOperationsQueryDTO query);
}

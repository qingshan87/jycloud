package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.entity.AgentModelTest;

/**
 * 模型连接测试记录服务契约。
 *
 * <p>当前测试记录由 AgentModelConfigService 统一写入；本接口保留实体级
 * 查询能力，避免调用方直接依赖 Mapper。</p>
 */
public interface AgentModelTestService extends IService<AgentModelTest> {

}

package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.entity.AgentModelTest;
import com.jycloud.service.agent.repository.mapper.AgentModelTestMapper;
import com.jycloud.service.agent.service.AgentModelTestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 模型连接测试记录实体服务实现。
 *
 * <p>不承载连接测试业务流程；测试编排和脱敏结果落库由
 * AgentModelConfigServiceImpl 负责。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentModelTestServiceImpl extends ServiceImpl<AgentModelTestMapper, AgentModelTest> implements AgentModelTestService {

}

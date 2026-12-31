package com.jycloud.api.agent.constant;

import com.jycloud.tool.common.constant.ServiceConstant;

/**
 * Agent 平台权限码。
 */
public interface AgentPermissionConstant {

    String MODEL_CONFIG_PREFIX = ServiceConstant.AGENT_NAME + ":model-config:";

    String MODEL_CONFIG_VIEW = MODEL_CONFIG_PREFIX + "view";

    String MODEL_CONFIG_EDIT = MODEL_CONFIG_PREFIX + "edit";

    String MODEL_CONFIG_PUBLISH = MODEL_CONFIG_PREFIX + "publish";

    String AGENT_PREFIX = ServiceConstant.AGENT_NAME + ":agent:";

    String AGENT_VIEW = AGENT_PREFIX + "view";

    String AGENT_EDIT = AGENT_PREFIX + "edit";

    String AGENT_PUBLISH = AGENT_PREFIX + "publish";

    String AGENT_USE = AGENT_PREFIX + "use";

    String AGENT_GRANT_EDIT = ServiceConstant.AGENT_NAME + ":agent-grant:edit";

    String AUDIT_PREFIX = ServiceConstant.AGENT_NAME + ":audit:";

    String AUDIT_VIEW = AUDIT_PREFIX + "view";
}

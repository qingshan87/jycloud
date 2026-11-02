package com.jycloud.web.mcp.runtime.security;

import com.jycloud.tool.common.context.LoginVal;

import java.util.Collection;
import java.util.Set;

public interface McpToolAuthorizer {

    Set<String> authorizedTools(LoginVal caller, Collection<String> toolNames);
}

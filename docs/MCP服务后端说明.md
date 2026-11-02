# JYCloud MCP 服务后端说明

## 模块

- `api/jy-mcp-api`：网关与 MCP 服务共享的实体、DTO、VO、常量和 API Key 校验契约。
- `service/jy-mcp-service`：工具、角色工具授权、API Key、审计等业务实现。
- `web/jy-mcp`：MCP Server、控制面接口和 Spring AI 动态工具运行时。
- `gateway`：MCP 路由、API Key 认证、临时平台 JWT 和内部认证标记。

服务名为 `jy-mcp`，默认端口 `6004`。

## 数据库

新环境执行：

1. `sql/mcp.sql`
2. `sql/mcp_menu.sql`
3. `sql/ucenter_mcp_menu.sql`

已经使用早期 `mcp.sql` 建过表的环境还需要执行：

1. `sql/mcp_upgrade_20261027.sql`
2. `sql/mcp_menu.sql`
3. `sql/ucenter_mcp_menu.sql`

`t_mcp_role_tool` 加入 `sys.tenant.tables`；`t_mcp_user_api_key` 加入
`sys.tenant.ignore-tables`，因为认证发生在无租户上下文的内部调用中，控制面查询和更新由
Service 层显式校验 `tenant_id`。

## 授权模型

```text
用户 -> t_user_authority(category=0) -> t_role
     -> t_mcp_role_tool -> t_mcp_tool
```

- 租户最大工具集 = 启用的 `tenant_admin`（默认租户还包含 `super_admin`）绑定的工具。
- 普通角色只能绑定租户最大工具集中的工具。
- 用户最终工具集为当前租户所有启用角色绑定工具的并集，再与租户最大工具集和启用工具求交集。
- 没有隐式全量授权，新工具必须显式绑定到管理员角色后才会进入租户范围。

## 路径

| 路径 | 调用方 | 认证 |
| --- | --- | --- |
| `/jy-mcp/mcp` | MCP 客户端 | `X-Mcp-Api-Key` |
| `/jy-mcp/system/mcp-tool/**` | 平台管理端 | 平台 JWT + `@RequirePermission` |
| `/jy-mcp/system/mcp-role-tool/**` | 管理端 | 平台 JWT + `@RequirePermission` |
| `/jy-mcp/system/mcp-api-key/**` | 管理端 | 平台 JWT + `@RequirePermission` |
| `/jy-mcp/system/mcp-call-log/**` | 管理端 | 平台 JWT + `@RequirePermission` |
| `/client/mcp-api-key/verify` | 网关内部 | API Key 校验，不开放网关路由 |

控制面权限码统一采用“服务名 + 控制器资源名 + 动作”格式，分别为
`jy-mcp:mcp-tool:view`、`jy-mcp:mcp-tool:edit`、`jy-mcp:mcp-role-tool:edit`、
`jy-mcp:mcp-api-key:view`、`jy-mcp:mcp-api-key:edit`、
`jy-mcp:mcp-api-key:reveal` 和 `jy-mcp:mcp-call-log:view`。升级已有环境时需重新执行
`sql/mcp_menu.sql` 和 `sql/ucenter_mcp_menu.sql`，后者会将早期 `mcp:*` 权限码迁移为新格式。

## MCP 客户端

```json
{
  "mcpServers": {
    "jycloud": {
      "url": "http://localhost:9000/jy-mcp/mcp",
      "headers": {
        "X-Mcp-Api-Key": "jymk_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx",
        "X-Mcp-Client": "codex"
      }
    }
  }
}
```

客户端必须同时接受 JSON 与 SSE 响应。实际客户端配置字段以其版本为准。

## 安全配置

生产环境必须通过环境变量或配置中心覆盖：

- `MCP_API_KEY_SECRET`

生产环境应禁止绕过网关直连 `jy-mcp`，或通过网络策略只允许网关访问内部校验接口。

## 审计

`t_mcp_call_log` 记录调用决策、用户、租户、工具、API Key、耗时、HTTP 状态和错误信息。
响应部分只保存脱敏摘要、字节数和 SHA-256，不保存完整响应正文。

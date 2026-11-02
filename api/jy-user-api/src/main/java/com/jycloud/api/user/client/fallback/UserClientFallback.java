package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 用户信息查询失败兜底。
 */
@Slf4j
@RequiredArgsConstructor
public class UserClientFallback implements IUserClient {

    private final IUserClient delegate;

    @Override
    public ServerResponse<UserVO> getUserById(String userId) {
        try {
            return delegate.getUserById(userId);
        } catch (Exception e) {
            log.error("根据用户 ID 查询用户失败, userId={}", userId, e);
            return ServerResponse.errorResponseCode(ResponseCode.SYSTEM_INTERNAL_ERROR);
        }
    }

    @Override
    public ServerResponse<List<UserVO>> getUsersByIds(List<String> userIds) {
        try {
            return delegate.getUsersByIds(userIds);
        } catch (Exception e) {
            log.error("批量查询用户失败, userIds={}", userIds, e);
            return ServerResponse.errorResponseCode(ResponseCode.SYSTEM_INTERNAL_ERROR);
        }
    }
}

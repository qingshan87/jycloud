package com.jycloud.service.user.cache;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.jycloud.tool.cache.helper.RedisCacheHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

import static com.jycloud.api.user.constant.UcConstant.USER_DATA_SCOPE_CACHE_PREFIX;

/**
 * 用户最终有效数据范围缓存。
 *
 * <p>缓存值包含数据范围版本和完整计算结果；版本不一致时视为未命中并回源。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserDataScopeCache {

    private static final long REDIS_TIMEOUT = 86400L;
    private static final String VERSION_FIELD = "version";
    private static final String DATA_FIELD = "data";

    private final RedisCacheHelper cacheHelper;

    /**
     * 缓存用户最终有效数据范围。
     *
     * @param scope 有效数据范围
     * @param userId 用户 ID
     * @param tenantId 租户 ID
     * @param version 当前数据范围版本
     */
    public void cacheScope(EffectiveDataScopeVO scope, Long userId, String tenantId, long version) {
        if (scope == null || userId == null || StringUtils.isBlank(tenantId)) {
            return;
        }
        JSONObject data = new JSONObject();
        data.put(VERSION_FIELD, version);
        data.put(DATA_FIELD, scope);
        cacheHelper.set(
                key(userId, tenantId),
                data.toJSONString(),
                REDIS_TIMEOUT,
                TimeUnit.SECONDS);
    }

    /**
     * 读取版本一致的用户数据范围缓存。
     *
     * @param userId 用户 ID
     * @param tenantId 租户 ID
     * @param version 当前数据范围版本
     * @return 有效范围；缓存缺失、内容损坏或版本不一致时返回 null
     */
    public EffectiveDataScopeVO getScope(Long userId, String tenantId, long version) {
        if (userId == null || StringUtils.isBlank(tenantId)) {
            return null;
        }
        Object cached = cacheHelper.get(key(userId, tenantId));
        if (cached == null) {
            return null;
        }
        try {
            JSONObject json = JSON.parseObject(String.valueOf(cached));
            if (json == null || json.getLongValue(VERSION_FIELD) != version) {
                return null;
            }
            return json.getObject(DATA_FIELD, EffectiveDataScopeVO.class);
        } catch (RuntimeException e) {
            log.warn("用户数据范围缓存解析失败: userId={}, tenantId={}", userId, tenantId, e);
            cacheHelper.delete(key(userId, tenantId));
            return null;
        }
    }

    /**
     * 删除指定用户的数据范围缓存。
     */
    public void del(Long userId, String tenantId) {
        if (userId == null || StringUtils.isBlank(tenantId)) {
            return;
        }
        cacheHelper.delete(key(userId, tenantId));
    }

    private String key(Long userId, String tenantId) {
        return USER_DATA_SCOPE_CACHE_PREFIX + userId + ":" + tenantId;
    }
}

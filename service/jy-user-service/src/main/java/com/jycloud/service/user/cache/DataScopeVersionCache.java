package com.jycloud.service.user.cache;

import com.jycloud.tool.cache.helper.RedisCacheHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import static com.jycloud.api.user.constant.UcConstant.DATA_SCOPE_VERSION_CACHE_PREFIX;

/**
 * 租户数据范围缓存版本号。
 *
 * <p>与功能权限版本独立，仅在 Redis 维护，不写入数据库。部门关系、用户角色、用户主部门或
 * 数据范围规则变化时递增版本，用户范围缓存按版本惰性失效。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataScopeVersionCache {

    private final RedisCacheHelper cacheHelper;

    /**
     * 递增租户数据范围版本，使该租户的全部用户范围缓存失效。
     *
     * @param tenantId 租户 ID
     */
    public void incr(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return;
        }
        long version = cacheHelper.incr(DATA_SCOPE_VERSION_CACHE_PREFIX + tenantId, 1L);
        if (version <= 0) {
            log.warn("数据范围版本递增失败: tenantId={}", tenantId);
        }
    }

    /**
     * 获取当前租户数据范围版本；不存在或非法时初始化为 1。
     *
     * @param tenantId 租户 ID
     * @return 数据范围版本
     */
    public long getVersion(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return 0L;
        }
        String key = DATA_SCOPE_VERSION_CACHE_PREFIX + tenantId;
        Object value = cacheHelper.get(key);
        if (value != null) {
            try {
                long version = Long.parseLong(String.valueOf(value));
                if (version >= 1) {
                    return version;
                }
            } catch (NumberFormatException e) {
                log.warn("数据范围版本号非法: {}", value);
            }
        }
        long version = cacheHelper.incr(key, 1L);
        return version > 0 ? version : 1L;
    }
}

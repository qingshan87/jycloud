package com.jycloud.service.mcp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.mcp.dto.McpApiKeyCreateDTO;
import com.jycloud.api.mcp.dto.McpApiKeyQueryDTO;
import com.jycloud.api.mcp.dto.McpApiKeyUpdateDTO;
import com.jycloud.api.mcp.entity.McpUserApiKey;
import com.jycloud.api.mcp.vo.McpApiKeyIdentityVO;
import com.jycloud.api.mcp.vo.McpUserApiKeySecretVo;
import com.jycloud.api.user.constant.TableColumnEnum;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.service.mcp.cache.McpUserApiKeyCache;
import com.jycloud.service.mcp.repository.mapper.McpUserApiKeyMapper;
import com.jycloud.service.mcp.service.McpUserApiKeyService;
import com.jycloud.service.mcp.support.McpApiKeyCipher;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.common.util.CommonUtil;
import com.jycloud.tool.common.util.DtoEntityUtil;
import com.jycloud.tool.mp.utils.SortUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.*;

/**
 * <p>
 * MCP 用户 API Key 服务实现类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpUserApiKeyServiceImpl extends ServiceImpl<McpUserApiKeyMapper, McpUserApiKey> implements McpUserApiKeyService {

    private static final String KEY_PREFIX = "jymk_";
    private static final int STATUS_DISABLED = 0;
    private static final int STATUS_ENABLED = 1;
    private static final int STATUS_EXPIRED = -1;
    private final McpUserApiKeyCache mcpUserApiKeyCache;
    private final McpApiKeyCipher keyCipher;
    private final TableFieldHandlerService tableFieldHandlerService;
    private final McpUserApiKeyUsageRecorder usageRecorder;

    @Override
    public IPage<McpUserApiKey> pageByCondition(McpApiKeyQueryDTO query) {
        expireOutdatedKeysForCurrentTenant();
        if (query == null) {
            query = new McpApiKeyQueryDTO();
        }
        McpUserApiKey entity = DtoEntityUtil.trans(query, McpUserApiKey.class);
        LambdaQueryWrapper<McpUserApiKey> wrapper = new LambdaQueryWrapper<>(entity);

        Page<McpUserApiKey> page = new Page<>();
        SortUtil.handlePageSortMulti(query, page, McpUserApiKey.ID, SortUtil.ORDER_DESC, false);

        Page<McpUserApiKey> result = this.baseMapper.selectPage(page, wrapper);

        fillRealname(result.getRecords());
        return result;
    }

    /**
     * 按 userId 批量回填用户真实姓名。展示字段回填失败不影响 API Key 列表查询。
     */
    private void fillRealname(List<McpUserApiKey> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        TableFieldMapDto mapping = new TableFieldMapDto();
        mapping.setColumn(TableColumnEnum.USER.getCode());
        mapping.setFieldMap(Map.of("userId", "realname"));

        TableFieldMapDto usernameMap = new TableFieldMapDto();
        usernameMap.setColumn(TableColumnEnum.USER.getCode());
        usernameMap.setFieldMap(Map.of("userId", "username"));
        try {
            tableFieldHandlerService.handleData(records, mapping, usernameMap);
        } catch (Exception e) {
            log.warn("【MCP API Key】回填用户真实姓名失败", e);
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public McpUserApiKeySecretVo createApiKey(McpApiKeyCreateDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT.getCode(), "用户ID不能为空");
        }
        if (dto.getExpiresAt() != null && !dto.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new SysException("过期时间必须晚于当前时间");
        }

        String rawKey = KEY_PREFIX + UUID.randomUUID().toString().replace("-", "");
        McpUserApiKey entity = new McpUserApiKey();
        entity.setUserId(dto.getUserId());
        entity.setKeyName(dto.getKeyName());
        entity.setKeyHash(keyCipher.sha256(rawKey));
        entity.setKeyCipher(keyCipher.encrypt(rawKey));
        entity.setExpiresAt(dto.getExpiresAt());
        entity.setStatus(STATUS_ENABLED);
        if (!this.save(entity)) {
            throw new SysException(ResponseCode.FAILURE.getCode(), "生成 API Key 失败");
        }

        McpUserApiKeySecretVo vo = DtoEntityUtil.trans(entity, McpUserApiKeySecretVo.class);
        vo.setApiKey(rawKey);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateKey(Long id, McpApiKeyUpdateDTO dto) {
        if (dto == null || (dto.getKeyName() == null && dto.getStatus() == null)) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT.getCode(), "没有需要修改的内容：名称与状态都未传");
        }
        McpUserApiKey existing = requireManagedKey(id);
        if (dto.getStatus() != null) {
            validateStatus(dto.getStatus());
            if (dto.getStatus() == STATUS_ENABLED && isExpired(existing)) {
                throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT.getCode(), "该密钥已过期，请续期后再启用");
            }
        }

        McpUserApiKey update = new McpUserApiKey();
        update.setId(id);
        update.setKeyName(dto.getKeyName());
        update.setStatus(dto.getStatus());
        this.updateById(update);

        if (dto.getStatus() != null && !Objects.equals(existing.getStatus(), dto.getStatus().intValue())) {
            evictCacheAfterCommit(existing.getKeyHash());
        }
    }

    @Override
    public McpUserApiKeySecretVo revealApiKey(Long id) {
        McpUserApiKey entity = requireManagedKey(id);
        if (StringUtils.isBlank(entity.getKeyCipher())) {
            throw new SysException(ResponseCode.FAILURE.getCode(),
                    "该密钥未保存密文，请重新生成");
        }
        String apiKey;
        try {
            apiKey = keyCipher.decrypt(entity.getKeyCipher());
        } catch (Exception e) {
            log.error("【MCP API Key】解密失败, id={}", id, e);
            throw new SysException(ResponseCode.FAILURE.getCode(), "密钥解密失败，请检查服务端加密配置");
        }
        McpUserApiKeySecretVo vo = DtoEntityUtil.trans(entity, McpUserApiKeySecretVo.class);
        vo.setApiKey(apiKey);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renew(Long id, LocalDateTime expiresAt) {
        McpUserApiKey existing = requireManagedKey(id);
        if (existing.getExpiresAt() == null && expiresAt == null) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT.getCode(),
                    "该 API Key 已经是长期有效");
        }
        if (expiresAt != null && !expiresAt.isAfter(LocalDateTime.now())) {
            throw new SysException("过期时间必须晚于当前时间");
        }
        if (expiresAt != null && existing.getExpiresAt() != null
                && expiresAt.isBefore(existing.getExpiresAt())) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT.getCode(),
                    "续期时间不能早于当前有效期");
        }
        int newStatus = Objects.equals(existing.getStatus(), STATUS_DISABLED)
                ? STATUS_DISABLED : STATUS_ENABLED;
        LambdaUpdateWrapper<McpUserApiKey> wrapper = new LambdaUpdateWrapper<McpUserApiKey>()
                .eq(McpUserApiKey::getId, id)
                .set(McpUserApiKey::getExpiresAt, expiresAt)
                .set(McpUserApiKey::getStatus, newStatus)
                .set(McpUserApiKey::getUpdateUid, currentUserId())
                .set(McpUserApiKey::getUpdateTime, LocalDateTime.now());
        if (this.baseMapper.update(null, wrapper) == 0) {
            throw new SysException("API Key 不存在");
        }
        evictCacheAfterCommit(existing.getKeyHash());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteApiKey(Long id) {
        McpUserApiKey entity = requireManagedKey(id);
        if (this.baseMapper.deleteById(id, currentUserId()) == 0) {
            throw new SysException("API Key 不存在");
        }
        evictCacheAfterCommit(entity.getKeyHash());
    }

    @Override
    public McpUserApiKey getByApiKey(String apiKey) {
        if (StringUtils.isBlank(apiKey)) {
            return null;
        }
        String keyHash = keyCipher.sha256(apiKey);
        McpUserApiKey userApiKey = getByKeyHash(keyHash);

        // 回填用户真实姓名
        fillRealname(Collections.singletonList(userApiKey));
        return userApiKey;
    }

    private McpUserApiKey getByKeyHash(String keyHash) {
        return CommonUtil.selectCacheByTemplate(
                () -> mcpUserApiKeyCache.get(keyHash, McpUserApiKey.class),
                () -> getByKeyHashFromDb(keyHash));
    }

    private McpUserApiKey getByKeyHashFromDb(String keyHash) {
        McpUserApiKey entity = baseMapper.selectByKeyHash(keyHash);
        if (entity == null) {
            return null;
        }
        mcpUserApiKeyCache.set(keyHash, entity);
        return entity;
    }

    @Override
    public McpApiKeyIdentityVO verify(String apiKey) {
        if (StringUtils.isBlank(apiKey)) {
            return null;
        }
        McpUserApiKey entity = getByApiKey(apiKey);
        if (!isUsable(entity)) {
            return null;
        }

        usageRecorder.updateLastUsed(entity);

        McpApiKeyIdentityVO identity = DtoEntityUtil.trans(entity, McpApiKeyIdentityVO.class);
        identity.setUserName(StringUtils.defaultIfBlank(
                entity.getUsername(), String.valueOf(entity.getUserId())));
        return identity;
    }

    private McpUserApiKey requireManagedKey(Long id) {
        if (id == null) {
            throw new SysException("API Key 不存在");
        }
        McpUserApiKey entity = this.getById(id);
        if (entity == null) {
            throw new SysException("API Key 不存在或不属于当前租户");
        }
        return entity;
    }

    /**
     * 刷新当前租户下已到期密钥的状态。tenant_id 由 MyBatis-Plus 租户拦截器自动追加。
     */
    private void expireOutdatedKeysForCurrentTenant() {
        LocalDateTime now = LocalDateTime.now();
        try {
            this.baseMapper.update(null, new LambdaUpdateWrapper<McpUserApiKey>()
                    .eq(McpUserApiKey::getStatus, STATUS_ENABLED)
                    .isNotNull(McpUserApiKey::getExpiresAt)
                    .le(McpUserApiKey::getExpiresAt, now)
                    .set(McpUserApiKey::getStatus, STATUS_EXPIRED)
                    .set(McpUserApiKey::getUpdateTime, now));
        } catch (Exception e) {
            log.warn("【MCP API Key】刷新当前租户过期状态失败，不影响列表查询", e);
        }
    }

    private void validateStatus(Integer status) {
        if (status == null || (status != STATUS_DISABLED && status != STATUS_ENABLED)) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT.getCode(),
                    "status 仅支持 1=启用、0=停用");
        }
    }

    private boolean isExpired(McpUserApiKey entity) {
        return entity == null
                || Objects.equals(entity.getStatus(), STATUS_EXPIRED)
                || (entity.getExpiresAt() != null && !entity.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    private boolean isUsable(McpUserApiKey entity) {
        return entity != null
                && Objects.equals(entity.getStatus(), STATUS_ENABLED)
                && (entity.getExpiresAt() == null || entity.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    private Long currentUserId() {
        String userId = UserContext.getUserId();
        return CommonUtil.stringToLong(userId);
    }

    private void evictCacheAfterCommit(String keyHash) {
        if (StringUtils.isBlank(keyHash)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    mcpUserApiKeyCache.delete(keyHash);
                }
            });
        } else {
            mcpUserApiKeyCache.delete(keyHash);
        }
    }
}

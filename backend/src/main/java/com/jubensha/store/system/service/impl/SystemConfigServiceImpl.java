package com.jubensha.store.system.service.impl;

import com.jubensha.store.system.service.SystemConfigService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.constant.RedisKeys;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.system.dto.ConfigItemDTO;
import com.jubensha.store.system.dto.ConfigSaveDTO;
import com.jubensha.store.system.entity.SysConfig;
import com.jubensha.store.system.mapper.SysConfigMapper;
import com.jubensha.store.system.vo.ConfigVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.jubensha.store.common.cache.KeyValueStore;
import com.jubensha.store.common.util.JsonUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 系统配置服务。
 *
 * <p>业务规则（支付超时、取消窗口、拼局截止、积分比例、DM 休息间隔等）全部走配置，
 * 保证「规则可配置、不硬编码」。读取时使用 Redis 缓存 60 秒，写操作后主动失效。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemConfigServiceImpl implements SystemConfigService {

    private static final String CACHE_KEY = RedisKeys.STAT_OVERVIEW + ":config";
    private static final Duration CACHE_TTL = Duration.ofSeconds(60);

    private final SysConfigMapper sysConfigMapper;
    private final KeyValueStore keyValueStore;

    /** 读取全部配置（带缓存），返回 key -> value */
    public Map<String, String> loadAll() {
        try {
            String cached = keyValueStore.get(CACHE_KEY).orElse(null);
            if (cached != null && !cached.isBlank()) {
                Map<String, String> map = JsonUtils.parseMap(cached).entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> String.valueOf(e.getValue())));
                if (!map.isEmpty()) {
                    return map;
                }
            }
        } catch (Exception e) {
            log.warn("读取配置缓存失败，回退数据库: {}", e.getMessage());
        }
        Map<String, String> result = sysConfigMapper.selectList(Wrappers.<SysConfig>lambdaQuery()
                        .eq(SysConfig::getDeleted, 0)).stream()
                .collect(Collectors.toMap(SysConfig::getConfigKey, SysConfig::getConfigValue, (a, b) -> b));
        try {
            if (!result.isEmpty()) {
                keyValueStore.set(CACHE_KEY, JsonUtils.toJson(result), CACHE_TTL);
            }
        } catch (Exception e) {
            log.warn("写入配置缓存失败: {}", e.getMessage());
        }
        return result;
    }

    public String getString(String key, String defaultValue) {
        String value = loadAll().get(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException e) {
            log.warn("配置 {} 不是合法整数，使用默认值 {}", key, defaultValue);
            return defaultValue;
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(getString(key, String.valueOf(defaultValue)).trim());
    }

    public BigDecimal getDecimal(String key, BigDecimal defaultValue) {
        try {
            return new BigDecimal(getString(key, defaultValue.toPlainString()).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** 分页/全量查询配置（管理端） */
    public List<ConfigVO> list(String group) {
        List<SysConfig> list = sysConfigMapper.selectList(Wrappers.<SysConfig>lambdaQuery()
                .eq(group != null && !group.isBlank(), SysConfig::getConfigGroup, group)
                .orderByAsc(SysConfig::getConfigGroup, SysConfig::getId));
        return list.stream().map(this::toVo).toList();
    }

    /** 批量保存配置并失效缓存 */
    @Transactional(rollbackFor = Exception.class)
    public int save(ConfigSaveDTO dto) {
        int updated = 0;
        for (ConfigItemDTO item : dto.getItems()) {
            SysConfig config = sysConfigMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                    .eq(SysConfig::getConfigKey, item.getConfigKey()).last("limit 1"));
            if (config == null) {
                continue;
            }
            if (config.getEditable() != null && config.getEditable() == 0) {
                continue;
            }
            config.setConfigValue(item.getConfigValue());
            updated += sysConfigMapper.updateById(config);
        }
        evictCache();
        return updated;
    }

    public void evictCache() {
        try {
            keyValueStore.delete(CACHE_KEY);
        } catch (Exception e) {
            log.warn("失效配置缓存失败: {}", e.getMessage());
        }
    }

    private ConfigVO toVo(SysConfig config) {
        ConfigVO vo = new ConfigVO();
        vo.setId(config.getId());
        vo.setConfigKey(config.getConfigKey());
        vo.setConfigValue(config.getConfigValue());
        vo.setConfigName(config.getConfigName());
        vo.setConfigGroup(config.getConfigGroup());
        vo.setValueType(config.getValueType());
        vo.setEditable(config.getEditable());
        vo.setRemark(config.getRemark());
        return vo;
    }

    /** 便于业务层直接取金额型配置 */
    public BigDecimal getMoney(String key, BigDecimal defaultValue) {
        return MoneyUtils.scale(getDecimal(key, defaultValue));
    }
}

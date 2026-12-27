package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.entity.SysConfig;
import com.rhzl.parking.mapper.SysConfigMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 平台级系统配置：平台命名、登录地址基址等。
 * <p>
 * 读多写少，落库 + 内存缓存；保存时刷新缓存，避免登录页每次都打库。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigService {

    private final SysConfigMapper configMapper;

    private final Map<String, String> cache = new ConcurrentHashMap<>();

    /** 默认值：库还没初始化时也能正常展示 */
    private static final Map<String, String> DEFAULTS = Map.of(
            SysConfig.PLATFORM_NAME, "智慧停车云平台",
            SysConfig.PLATFORM_SUBTITLE, "Multi-Tenant Parking Cloud",
            SysConfig.LOGIN_BASE_URL, "http://localhost:5173"
    );

    @PostConstruct
    public void init() {
        warmUp();
    }

    public String get(String key) {
        String cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        SysConfig config = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, key).last("limit 1"));
        String value = config == null || !StringUtils.hasText(config.getConfigValue())
                ? DEFAULTS.getOrDefault(key, "")
                : config.getConfigValue();
        cache.put(key, value);
        return value;
    }

    /**
     * 登录页等匿名场景用：只返回展示性配置
     */
    public Map<String, String> publicConfig() {
        Map<String, String> result = new HashMap<>();
        result.put("platformName", get(SysConfig.PLATFORM_NAME));
        result.put("platformSubtitle", get(SysConfig.PLATFORM_SUBTITLE));
        return result;
    }

    /**
     * 超管看完整配置
     */
    public Map<String, String> allConfig() {
        Map<String, String> result = new HashMap<>();
        result.put("platformName", get(SysConfig.PLATFORM_NAME));
        result.put("platformSubtitle", get(SysConfig.PLATFORM_SUBTITLE));
        result.put("loginBaseUrl", get(SysConfig.LOGIN_BASE_URL));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, String> save(Map<String, String> values) {
        values.forEach((key, value) -> {
            if (!SysConfig.PLATFORM_NAME.equals(key)
                    && !SysConfig.PLATFORM_SUBTITLE.equals(key)
                    && !SysConfig.LOGIN_BASE_URL.equals(key)) {
                return;
            }
            String v = value == null ? "" : value.trim();
            SysConfig existed = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                    .eq(SysConfig::getConfigKey, key).last("limit 1"));
            if (existed == null) {
                existed = new SysConfig();
                existed.setConfigKey(key);
                existed.setConfigValue(v);
                configMapper.insert(existed);
            } else {
                existed.setConfigValue(v);
                configMapper.updateById(existed);
            }
        });
        cache.clear();
        log.info("平台配置已更新：{}", values.keySet());
        return allConfig();
    }

    /** 启动时预热，避免首屏缺失 */
    public void warmUp() {
        try {
            List<SysConfig> list = configMapper.selectList(null);
            list.forEach(c -> {
                if (StringUtils.hasText(c.getConfigValue())) {
                    cache.put(c.getConfigKey(), c.getConfigValue());
                }
            });
        } catch (Exception e) {
            log.warn("读取平台配置失败，使用默认值：{}", e.getMessage());
        }
    }
}

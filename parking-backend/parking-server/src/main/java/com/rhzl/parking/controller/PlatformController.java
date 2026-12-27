package com.rhzl.parking.controller;

import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 平台设置（超级管理员）：平台命名、登录地址基址
 * <p>
 * /public-config 免登录 —— 登录页要显示平台名称，此时还没有 token。
 */
@Tag(name = "12-平台设置")
@RestController
@RequestMapping("/api/platform")
@RequiredArgsConstructor
public class PlatformController {

    private final SysConfigService configService;

    @Operation(summary = "平台展示信息（免登录，登录页用）")
    @GetMapping("/public-config")
    public R<Map<String, String>> publicConfig() {
        return R.ok(configService.publicConfig());
    }

    @Operation(summary = "平台完整配置（仅超级管理员）")
    @GetMapping("/config")
    public R<Map<String, String>> config() {
        requireSuperAdmin();
        return R.ok(configService.allConfig());
    }

    @Operation(summary = "保存平台配置（仅超级管理员）")
    @PostMapping("/config")
    public R<Map<String, String>> save(@RequestBody Map<String, String> values) {
        requireSuperAdmin();
        return R.ok(configService.save(values));
    }

    private void requireSuperAdmin() {
        if (!TenantContext.isPlatform()) {
            throw new BizException(403, "仅超级管理员可修改平台设置");
        }
    }
}

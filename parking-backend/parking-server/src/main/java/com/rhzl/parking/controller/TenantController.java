package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.TenantDTO;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.entity.Tenant;
import com.rhzl.parking.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 租户管理：列表/统计属于平台运营，当前租户信息与下拉选项所有登录用户可用
 */
@Tag(name = "10-租户管理")
@RestController
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @Operation(summary = "当前租户信息")
    @GetMapping("/current")
    public R<TenantDTO> current() {
        return R.ok(tenantService.current());
    }

    @Operation(summary = "登录页租户选项（免登录，仅编码与名称）")
    @GetMapping("/public-options")
    public R<List<Map<String, Object>>> publicOptions() {
        return R.ok(tenantService.options().stream()
                .map(t -> Map.<String, Object>of("tenantCode", t.getTenantCode(), "tenantName", t.getTenantName()))
                .toList());
    }

    @Operation(summary = "登录页按短链/编码/域名定位租户（免登录）")
    @GetMapping("/login-tenant")
    public R<Map<String, Object>> loginTenant(@RequestParam(required = false) String tenant,
                                              @RequestParam(required = false) String path,
                                              @RequestParam(required = false) String domain) {
        Tenant found = tenantService.resolveLogin(tenant, path, domain);
        if (found == null) {
            return R.ok(null);
        }
        return R.ok(Map.of("tenantCode", found.getTenantCode(),
                "tenantName", found.getTenantName(),
                "loginPath", found.getLoginPath() == null ? "" : found.getLoginPath(),
                "loginDomain", found.getLoginDomain() == null ? "" : found.getLoginDomain()));
    }

    @Operation(summary = "启用/停用租户管理员账号（仅超级管理员）")
    @PostMapping("/{id}/admin/status")
    public R<Void> changeAdminStatus(@PathVariable Long id, @RequestParam Integer status) {
        requirePlatform();
        tenantService.changeAdminStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "租户下拉选项（平台运营切换租户）")
    @GetMapping("/options")
    public R<List<Tenant>> options() {
        return R.ok(tenantService.options());
    }

    @Operation(summary = "租户列表（含车场数、车位数、今日收入，仅平台运营）")
    @GetMapping("/list")
    public R<List<TenantDTO>> list() {
        requirePlatform();
        return R.ok(tenantService.listWithStats());
    }

    @Operation(summary = "租户详情（仅平台运营）")
    @GetMapping("/{id}")
    public R<TenantDTO> detail(@PathVariable Long id) {
        requirePlatform();
        return R.ok(tenantService.detail(id));
    }

    @Operation(summary = "新建租户（仅平台运营）")
    @PostMapping
    public R<Tenant> create(@RequestBody Tenant tenant) {
        requirePlatform();
        return R.ok(tenantService.create(tenant));
    }

    @Operation(summary = "修改租户（仅平台运营）")
    @PutMapping
    public R<Tenant> update(@RequestBody Tenant tenant) {
        requirePlatform();
        return R.ok(tenantService.update(tenant));
    }

    @Operation(summary = "重置租户管理员密码（仅平台运营）")
    @PostMapping("/{id}/admin/password")
    public R<Void> resetAdminPassword(@PathVariable Long id, @RequestParam String password) {
        requirePlatform();
        tenantService.resetAdminPassword(id, password);
        return R.ok();
    }

    @Operation(summary = "启用/停用租户（仅平台运营）")
    @PostMapping("/{id}/status")
    public R<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        requirePlatform();
        tenantService.changeStatus(id, status);
        return R.ok();
    }

    /**
     * 平台权限校验：租户管理员即使手工改请求头也进不来（Filter 层只认 token 里的 scope）
     */
    private void requirePlatform() {
        if (!TenantContext.isPlatform()) {
            throw new BizException(403, "仅平台运营可操作租户");
        }
    }
}

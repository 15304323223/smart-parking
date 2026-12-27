package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.LoginRequest;
import com.rhzl.parking.api.dto.LoginResult;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.common.util.TokenUtil;
import com.rhzl.parking.entity.SysUser;
import com.rhzl.parking.entity.Tenant;
import com.rhzl.parking.mapper.SysUserMapper;
import com.rhzl.parking.mapper.TenantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 运营后台登录（多租户，账号自带停车场归属）。
 * <p>
 * 登录只要「账号 + 密码」：账号在 sys_user 里全局唯一（uk_username），
 * 拿到账号就知道是哪个停车场的，前端不需要先选租户。
 * <p>
 * 三种入口：
 * 1. 通用登录页：只填账号密码，按账号自动定位停车场；
 * 2. 显式消歧：写成「账号@租户编码」（如 admin@T002），历史同名数据也能登；
 * 3. 专属登录入口（?path=t001）：带 tenantCode，限定在该停车场内校验，防止从 A 的入口登进 B。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final TenantMapper tenantMapper;

    public LoginResult login(LoginRequest request) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        String tenantCode = StringUtils.hasText(request.getTenantCode()) ? request.getTenantCode().trim() : null;

        // 支持「账号@租户编码」写法：同名账号跨租户时的显式消歧
        int at = username.indexOf('@');
        if (at > 0) {
            tenantCode = username.substring(at + 1).trim();
            username = username.substring(0, at).trim();
        }

        Tenant entryTenant = StringUtils.hasText(tenantCode) ? resolveTenant(tenantCode) : null;
        List<SysUser> candidates = findCandidates(username, entryTenant);
        if (candidates.isEmpty()) {
            throw new BizException(401, entryTenant == null
                    ? "账号或密码错误"
                    : "该停车场下没有此账号：" + username);
        }

        // 用密码做二次消歧：密码对得上的那个才是本人
        List<SysUser> matched = candidates.stream()
                .filter(u -> u.getPassword() != null && u.getPassword().equals(request.getPassword()))
                .toList();
        if (matched.isEmpty()) {
            throw new BizException(401, "账号或密码错误");
        }
        if (matched.size() > 1) {
            String codes = matched.stream()
                    .map(u -> tenantCodeOf(u.getTenantId()))
                    .filter(StringUtils::hasText)
                    .distinct()
                    .reduce((a, b) -> a + "、" + b)
                    .orElse("多个停车场");
            throw new BizException(400, "账号 " + username + " 同时存在于 " + codes
                    + "，请用「" + username + "@租户编码」登录（如 " + username + "@T001）");
        }

        SysUser user = matched.get(0);
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(401, "账号已停用，请联系管理员");
        }

        boolean platform = SysUser.ROLE_PLATFORM.equalsIgnoreCase(user.getRole());
        Tenant tenant;
        if (platform) {
            // 超级管理员：从专属入口进来就进那个停车场，否则进默认停车场，登录后可自由切换
            tenant = entryTenant != null ? entryTenant : firstActiveTenant();
            if (tenant == null) {
                throw new BizException(401, "没有可用的停车场，请先在租户管理里创建");
            }
        } else {
            Long tenantId = user.getTenantId();
            if (tenantId == null || tenantId <= 0) {
                throw new BizException(401, "该账号未绑定停车场，请联系平台运营");
            }
            tenant = tenantMapper.selectById(tenantId);
            if (tenant == null || tenant.getStatus() == null || tenant.getStatus() == 0) {
                throw new BizException(401, "所属停车场已停用，请联系平台运营");
            }
            if (entryTenant != null && !entryTenant.getId().equals(tenantId)) {
                throw new BizException(401, "该账号不属于本停车场");
            }
        }

        String scope = platform ? TenantContext.SCOPE_PLATFORM : TenantContext.SCOPE_TENANT;
        String token = TokenUtil.create(user.getId(), tenant.getId(), scope);

        LoginResult result = LoginResult.of(token, user.getUsername(), user.getRealName(), user.getRole());
        result.setTenantId(tenant.getId());
        result.setTenantCode(tenant.getTenantCode());
        result.setTenantName(tenant.getTenantName());
        return result;
    }

    private Tenant resolveTenant(String tenantCode) {
        Tenant tenant = tenantMapper.selectOne(Wrappers.<Tenant>lambdaQuery()
                .eq(Tenant::getTenantCode, tenantCode).last("limit 1"));
        if (tenant == null) {
            throw new BizException(401, "停车场编码不存在：" + tenantCode);
        }
        if (tenant.getStatus() == null || tenant.getStatus() == 0) {
            throw new BizException(401, "所属停车场已停用，请联系平台运营");
        }
        return tenant;
    }

    /**
     * 按账号找候选用户。
     * <p>
     * 不指定停车场时：sys_user 不在租户插件自动过滤范围内，直接全库按账号查 —— 账号全局唯一，正常只命中一条。
     * 指定停车场时：限定该停车场 + 平台账号（超级管理员可以用任意停车场的入口登录）。
     */
    private List<SysUser> findCandidates(String username, Tenant entryTenant) {
        var query = Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username);
        if (entryTenant != null) {
            query.and(w -> w.eq(SysUser::getTenantId, entryTenant.getId())
                    .or().eq(SysUser::getRole, SysUser.ROLE_PLATFORM));
        }
        query.orderByAsc(SysUser::getId);
        return userMapper.selectList(query);
    }

    private String tenantCodeOf(Long tenantId) {
        if (tenantId == null) {
            return null;
        }
        if (tenantId == 0L) {
            return "PLATFORM";
        }
        Tenant t = tenantMapper.selectById(tenantId);
        return t == null ? null : t.getTenantCode();
    }

    private Tenant firstActiveTenant() {
        return tenantMapper.selectOne(Wrappers.<Tenant>lambdaQuery()
                .eq(Tenant::getStatus, 1)
                .orderByAsc(Tenant::getId)
                .last("limit 1"));
    }
}

package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.TenantDTO;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.SysUser;
import com.rhzl.parking.entity.Tenant;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkingOrderMapper;
import com.rhzl.parking.mapper.SysUserMapper;
import com.rhzl.parking.mapper.TenantMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 租户管理（平台运营视角）：租户 CRUD + 用量统计。
 * <p>
 * 这里是唯一允许跨租户查询的地方，全部统计都显式限定 tenant_id，
 * 或者用 TenantContext.executeAs 切到目标租户上下文取数。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantMapper tenantMapper;
    private final ParkLotMapper lotMapper;
    private final ParkingOrderMapper orderMapper;
    private final SysUserMapper userMapper;

    public List<TenantDTO> listWithStats() {
        List<Tenant> tenants = tenantMapper.selectList(Wrappers.<Tenant>lambdaQuery()
                .orderByAsc(Tenant::getId));
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime tomorrowStart = todayStart.plusDays(1);
        List<TenantDTO> result = new ArrayList<>();
        for (Tenant tenant : tenants) {
            TenantDTO dto = toDTO(tenant);
            List<ParkLot> lots = TenantContext.executeWithout(() -> lotMapper.selectList(
                    Wrappers.<ParkLot>lambdaQuery().eq(ParkLot::getTenantId, tenant.getId())));
            dto.setLotCount((long) lots.size());
            dto.setSpaceCount(lots.stream()
                    .mapToLong(l -> l.getTotalSpace() == null ? 0 : l.getTotalSpace()).sum());
            Long users = TenantContext.executeWithout(() -> userMapper.selectCount(
                    Wrappers.<SysUser>lambdaQuery().eq(SysUser::getTenantId, tenant.getId())));
            dto.setUserCount(users == null ? 0 : users);
            SysUser admin = TenantContext.executeWithout(() -> userMapper.selectOne(
                    Wrappers.<SysUser>lambdaQuery()
                            .eq(SysUser::getTenantId, tenant.getId())
                            .eq(SysUser::getRole, SysUser.ROLE_ADMIN)
                            .orderByAsc(SysUser::getId)
                            .last("limit 1")));
            if (admin != null) {
                dto.setAdminId(admin.getId());
                dto.setAdminUsername(admin.getUsername());
                dto.setAdminStatus(admin.getStatus());
            }
            BigDecimal revenue = TenantContext.executeAs(tenant.getId(),
                    () -> orderMapper.sumPaidAmount(todayStart, tomorrowStart));
            dto.setTodayRevenue(revenue == null ? BigDecimal.ZERO : revenue);
            result.add(dto);
        }
        return result;
    }

    public TenantDTO detail(Long id) {
        Tenant tenant = tenantMapper.selectById(id);
        if (tenant == null) {
            throw new BizException("租户不存在");
        }
        TenantDTO dto = toDTO(tenant);
        SysUser admin = TenantContext.executeWithout(() -> userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getTenantId, id)
                        .eq(SysUser::getRole, SysUser.ROLE_ADMIN)
                        .orderByAsc(SysUser::getId)
                        .last("limit 1")));
        if (admin != null) {
            dto.setAdminId(admin.getId());
            dto.setAdminUsername(admin.getUsername());
            dto.setAdminStatus(admin.getStatus());
        }
        return dto;
    }

    /**
     * 平台运营重置某租户管理员密码（管理员忘记密码时的兜底通道）
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetAdminPassword(Long tenantId, String password) {
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new BizException("密码至少 6 位");
        }
        SysUser admin = TenantContext.executeWithout(() -> userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getTenantId, tenantId)
                        .eq(SysUser::getRole, SysUser.ROLE_ADMIN)
                        .orderByAsc(SysUser::getId)
                        .last("limit 1")));
        if (admin == null) {
            throw new BizException("该租户还没有管理员账号");
        }
        admin.setPassword(password);
        admin.setStatus(1);
        userMapper.updateById(admin);
        log.info("平台重置租户 {} 管理员 {} 的密码", tenantId, admin.getUsername());
    }

    /**
     * 当前登录用户所在租户（任意角色都可查，前端顶部徽标用）
     */
    public TenantDTO current() {
        Long tenantId = TenantContext.currentOrDefault();
        Tenant tenant = tenantMapper.selectById(tenantId);
        if (tenant == null) {
            throw new BizException("当前租户不存在");
        }
        return toDTO(tenant);
    }

    @Transactional(rollbackFor = Exception.class)
    public Tenant create(Tenant tenant) {
        if (!StringUtils.hasText(tenant.getTenantCode()) || !StringUtils.hasText(tenant.getTenantName())) {
            throw new BizException("租户编码与名称不能为空");
        }
        if (!tenant.getTenantCode().matches("[A-Za-z0-9_-]{2,32}")) {
            throw new BizException("租户编码只能包含字母、数字、下划线、中划线（2-32 位）");
        }
        Long exists = tenantMapper.selectCount(Wrappers.<Tenant>lambdaQuery()
                .eq(Tenant::getTenantCode, tenant.getTenantCode()));
        if (exists != null && exists > 0) {
            throw new BizException("租户编码已存在：" + tenant.getTenantCode());
        }
        String adminUsername = StringUtils.hasText(tenant.getAdminUsername())
                ? tenant.getAdminUsername().trim()
                : tenant.getTenantCode().toLowerCase() + "admin";
        if (!adminUsername.matches("[A-Za-z0-9_]{3,32}")) {
            throw new BizException("管理员账号只能包含字母、数字、下划线（3-32 位）");
        }
        String adminPassword = StringUtils.hasText(tenant.getAdminPassword())
                ? tenant.getAdminPassword().trim()
                : "123456";
        if (adminPassword.length() < 6) {
            throw new BizException("管理员初始密码至少 6 位");
        }

        // 登录短链默认取租户编码小写，便于 /#/login?path=t001 直达
        if (!StringUtils.hasText(tenant.getLoginPath())) {
            tenant.setLoginPath(tenant.getTenantCode().toLowerCase());
        }
        checkLoginPath(tenant.getLoginPath(), null);
        checkLoginDomain(tenant.getLoginDomain(), null);

        tenant.setId(null);
        tenant.setStatus(tenant.getStatus() == null ? 1 : tenant.getStatus());
        tenant.setCreateTime(LocalDateTime.now());
        tenant.setUpdateTime(LocalDateTime.now());
        tenantMapper.insert(tenant);

        // 新租户要能立刻登录，必须同时建一个管理员账号（账号唯一键是 tenant_id + username）
        TenantContext.runWithout(() -> {
            SysUser admin = new SysUser();
            admin.setTenantId(tenant.getId());
            admin.setUsername(adminUsername);
            admin.setPassword(adminPassword);
            admin.setRealName(StringUtils.hasText(tenant.getAdminRealName())
                    ? tenant.getAdminRealName().trim()
                    : tenant.getTenantName() + "管理员");
            admin.setRole(SysUser.ROLE_ADMIN);
            admin.setStatus(1);
            admin.setCreateTime(LocalDateTime.now());
            userMapper.insert(admin);
        });
        tenant.setAdminUsername(adminUsername);
        log.info("新建租户: {} - {}，管理员账号 {}", tenant.getTenantCode(), tenant.getTenantName(), adminUsername);
        return tenant;
    }

    @Transactional(rollbackFor = Exception.class)
    public Tenant update(Tenant tenant) {
        Tenant existed = tenantMapper.selectById(tenant.getId());
        if (existed == null) {
            throw new BizException("租户不存在");
        }
        // 租户编码是登录标识，不允许改，避免老 token / 账号串租户
        existed.setTenantName(tenant.getTenantName());
        existed.setContact(tenant.getContact());
        existed.setPhone(tenant.getPhone());
        existed.setExpireDate(tenant.getExpireDate());
        existed.setRemark(tenant.getRemark());
        if (tenant.getLoginPath() != null) {
            String path = tenant.getLoginPath().trim().toLowerCase();
            checkLoginPath(path, existed.getId());
            existed.setLoginPath(path);
        }
        if (tenant.getLoginDomain() != null) {
            String domain = tenant.getLoginDomain().trim().toLowerCase();
            checkLoginDomain(domain, existed.getId());
            existed.setLoginDomain(domain);
        }
        existed.setUpdateTime(LocalDateTime.now());
        tenantMapper.updateById(existed);
        return existed;
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer status) {
        Tenant tenant = tenantMapper.selectById(id);
        if (tenant == null) {
            throw new BizException("租户不存在");
        }
        tenant.setStatus(status == null || status == 0 ? 0 : 1);
        tenant.setUpdateTime(LocalDateTime.now());
        tenantMapper.updateById(tenant);
        log.info("租户 {} 状态改为 {}", tenant.getTenantCode(), tenant.getStatus());
    }

    /**
     * 登录页按「租户编码 / 登录短链 / 独立域名」定位租户（免登录，只回编码与名称）
     */
    public Tenant resolveLogin(String tenantCode, String path, String domain) {
        Tenant tenant = null;
        if (StringUtils.hasText(tenantCode)) {
            tenant = tenantMapper.selectOne(Wrappers.<Tenant>lambdaQuery()
                    .eq(Tenant::getTenantCode, tenantCode.trim()).last("limit 1"));
        }
        if (tenant == null && StringUtils.hasText(path)) {
            tenant = tenantMapper.selectOne(Wrappers.<Tenant>lambdaQuery()
                    .eq(Tenant::getLoginPath, path.trim().toLowerCase()).last("limit 1"));
        }
        if (tenant == null && StringUtils.hasText(domain)) {
            tenant = tenantMapper.selectOne(Wrappers.<Tenant>lambdaQuery()
                    .eq(Tenant::getLoginDomain, domain.trim().toLowerCase()).last("limit 1"));
        }
        if (tenant != null && (tenant.getStatus() == null || tenant.getStatus() == 0)) {
            throw new BizException(403, "该租户已停用，请联系平台运营");
        }
        return tenant;
    }

    /**
     * 超级管理员启用 / 停用某个租户的管理员账号
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeAdminStatus(Long tenantId, Integer status) {
        SysUser admin = TenantContext.executeWithout(() -> userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getTenantId, tenantId)
                        .eq(SysUser::getRole, SysUser.ROLE_ADMIN)
                        .orderByAsc(SysUser::getId)
                        .last("limit 1")));
        if (admin == null) {
            throw new BizException("该租户还没有管理员账号");
        }
        admin.setStatus(status == null || status == 0 ? 0 : 1);
        userMapper.updateById(admin);
        log.info("租户 {} 管理员 {} 状态改为 {}", tenantId, admin.getUsername(), admin.getStatus());
    }

    private void checkLoginPath(String loginPath, Long selfId) {
        if (!StringUtils.hasText(loginPath)) {
            return;
        }
        if (!loginPath.matches("[a-z0-9-]{2,32}")) {
            throw new BizException("登录短链只能是小写字母、数字、中划线（2-32 位）");
        }
        Long exists = tenantMapper.selectCount(Wrappers.<Tenant>lambdaQuery()
                .eq(Tenant::getLoginPath, loginPath)
                .ne(selfId != null, Tenant::getId, selfId));
        if (exists != null && exists > 0) {
            throw new BizException("登录短链已被占用：" + loginPath);
        }
    }

    private void checkLoginDomain(String loginDomain, Long selfId) {
        if (!StringUtils.hasText(loginDomain)) {
            return;
        }
        if (!loginDomain.matches("[a-z0-9.-]{4,128}")) {
            throw new BizException("登录域名格式不正确");
        }
        Long exists = tenantMapper.selectCount(Wrappers.<Tenant>lambdaQuery()
                .eq(Tenant::getLoginDomain, loginDomain)
                .ne(selfId != null, Tenant::getId, selfId));
        if (exists != null && exists > 0) {
            throw new BizException("登录域名已被占用：" + loginDomain);
        }
    }

    /**
     * 租户下拉选项（平台切换租户用）
     */
    public List<Tenant> options() {
        return tenantMapper.selectList(Wrappers.<Tenant>lambdaQuery()
                .eq(Tenant::getStatus, 1)
                .orderByAsc(Tenant::getId));
    }

    private TenantDTO toDTO(Tenant tenant) {
        TenantDTO dto = new TenantDTO();
        dto.setId(tenant.getId());
        dto.setTenantCode(tenant.getTenantCode());
        dto.setTenantName(tenant.getTenantName());
        dto.setContact(tenant.getContact());
        dto.setPhone(tenant.getPhone());
        dto.setStatus(tenant.getStatus());
        dto.setExpireDate(tenant.getExpireDate());
        dto.setLoginPath(tenant.getLoginPath());
        dto.setLoginDomain(tenant.getLoginDomain());
        dto.setRemark(tenant.getRemark());
        dto.setCreateTime(tenant.getCreateTime());
        return dto;
    }
}

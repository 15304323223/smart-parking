package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.entity.SysUser;
import com.rhzl.parking.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 账号管理（租户内的管理员 / 操作员）。
 * <p>
 * 注意：sys_user 在租户插件的忽略表里（登录本身要先查账号表，不能自动过滤），
 * 所以这里所有条件都必须显式带上 tenant_id，否则会看到别的租户的账号。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserService {

    private final SysUserMapper userMapper;

    /**
     * 当前租户的账号分页（不返回密码）
     */
    public Page<SysUser> page(int pageNum, int pageSize, String keyword) {
        requireAdmin();
        Long tenantId = TenantContext.currentOrDefault();
        LambdaQueryWrapper<SysUser> query = Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, tenantId)
                .ne(SysUser::getRole, SysUser.ROLE_PLATFORM)
                .orderByAsc(SysUser::getId);
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            query.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getRealName, kw));
        }
        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNum, pageSize), query);
        page.getRecords().forEach(u -> u.setPassword(null));
        return page;
    }

    @Transactional(rollbackFor = Exception.class)
    public SysUser create(SysUser user) {
        requireAdmin();
        Long tenantId = TenantContext.currentOrDefault();
        validateUsername(user.getUsername());
        validatePassword(user.getPassword());
        String role = normalizeRole(user.getRole());
        // 账号是「全平台唯一」的：登录只要账号密码就能定位到停车场，所以不能跨租户重名
        SysUser sameName = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, user.getUsername())
                .last("limit 1"));
        if (sameName != null) {
            throw new BizException(400, sameName.getTenantId().equals(tenantId)
                    ? "该账号已存在：" + user.getUsername()
                    : "账号 " + user.getUsername() + " 已被其他停车场占用，请换一个（建议加停车场或岗亭前缀）");
        }
        user.setId(null);
        user.setTenantId(tenantId);
        user.setRole(role);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
        log.info("租户 {} 新建账号 {}（{}）", tenantId, user.getUsername(), role);
        return user;
    }

    /**
     * 修改账号：只允许改姓名 / 角色 / 启停，用户名和密码走单独接口
     */
    @Transactional(rollbackFor = Exception.class)
    public SysUser update(SysUser user) {
        requireAdmin();
        SysUser existed = loadInTenant(user.getId());
        if (StringUtils.hasText(user.getRealName())) {
            existed.setRealName(user.getRealName());
        }
        if (StringUtils.hasText(user.getRole())) {
            existed.setRole(normalizeRole(user.getRole()));
        }
        if (user.getStatus() != null) {
            if (user.getStatus() == 0 && existed.getId().equals(TenantContext.currentUserId())) {
                throw new BizException("不能停用当前登录的账号");
            }
            existed.setStatus(user.getStatus() == 0 ? 0 : 1);
        }
        userMapper.updateById(existed);
        return existed;
    }

    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id, String password) {
        requireAdmin();
        validatePassword(password);
        SysUser existed = loadInTenant(id);
        existed.setPassword(password);
        userMapper.updateById(existed);
        log.info("租户 {} 重置账号 {} 密码", existed.getTenantId(), existed.getUsername());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireAdmin();
        SysUser existed = loadInTenant(id);
        if (existed.getId().equals(TenantContext.currentUserId())) {
            throw new BizException("不能删除当前登录的账号");
        }
        // 每个租户至少保留一个启用状态的管理员，避免把自己锁在门外
        if (SysUser.ROLE_ADMIN.equalsIgnoreCase(existed.getRole())) {
            Long others = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getTenantId, existed.getTenantId())
                    .eq(SysUser::getRole, SysUser.ROLE_ADMIN)
                    .ne(SysUser::getId, existed.getId()));
            if (others == null || others == 0) {
                throw new BizException("该租户至少要保留一个管理员账号");
            }
        }
        userMapper.deleteById(existed.getId());
    }

    /**
     * 取本租户下的账号，防止用别人的 id 越权操作
     */
    private SysUser loadInTenant(Long id) {
        if (id == null) {
            throw new BizException("账号 ID 不能为空");
        }
        Long tenantId = TenantContext.currentOrDefault();
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getId, id)
                .eq(SysUser::getTenantId, tenantId)
                .last("limit 1"));
        if (user == null) {
            throw new BizException(404, "账号不存在或不属于当前租户");
        }
        if (SysUser.ROLE_PLATFORM.equalsIgnoreCase(user.getRole())) {
            throw new BizException(403, "平台账号不在此管理");
        }
        return user;
    }

    private void requireAdmin() {
        if (TenantContext.isPlatform()) {
            return;
        }
        Long userId = TenantContext.currentUserId();
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        SysUser current = userMapper.selectById(userId);
        if (current == null || !SysUser.ROLE_ADMIN.equalsIgnoreCase(current.getRole())) {
            throw new BizException(403, "仅租户管理员可管理账号");
        }
    }

    private String normalizeRole(String role) {
        if (!StringUtils.hasText(role)) {
            return SysUser.ROLE_STAFF;
        }
        String value = role.trim().toUpperCase();
        if (!SysUser.ROLE_ADMIN.equals(value) && !SysUser.ROLE_STAFF.equals(value)) {
            throw new BizException("角色只能是 ADMIN（管理员）或 STAFF（操作员）");
        }
        return value;
    }

    private void validateUsername(String username) {
        if (!StringUtils.hasText(username)) {
            throw new BizException("账号不能为空");
        }
        if (!username.matches("[A-Za-z0-9_]{3,32}")) {
            throw new BizException("账号只能包含字母、数字、下划线（3-32 位）");
        }
    }

    private void validatePassword(String password) {
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new BizException("密码至少 6 位");
        }
    }
}

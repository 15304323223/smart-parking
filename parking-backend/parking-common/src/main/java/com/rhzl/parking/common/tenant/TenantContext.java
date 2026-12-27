package com.rhzl.parking.common.tenant;

import java.util.function.Supplier;

/**
 * 租户上下文：一次请求/一次任务内的「当前租户」。
 * <p>
 * 三个来源，优先级从高到低：
 * 1. 平台运营显式切换（请求头 X-Tenant-Id，仅 PLATFORM 角色生效）
 * 2. 登录 token 里携带的 tenantId
 * 3. 匿名入口（设备上报、小程序、大屏）通过车场编码反查后绑定
 */
public final class TenantContext {

    /** 兜底租户：没有任何信息的匿名请求默认走租户 1，避免 SQL 少了条件导致全表数据 */
    public static final Long DEFAULT_TENANT_ID = 1L;

    /** 平台运营身份（可以跨租户），写在 token 里的 scope */
    public static final String SCOPE_PLATFORM = "PLATFORM";
    public static final String SCOPE_TENANT = "TENANT";

    private static final ThreadLocal<Long> TENANT = new ThreadLocal<>();
    /** 当前登录账号 ID（操作人审计、禁止停用自己） */
    private static final ThreadLocal<Long> USER = new ThreadLocal<>();
    private static final ThreadLocal<String> SCOPE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> IGNORE = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long tenantId) {
        if (tenantId == null) {
            return;
        }
        TENANT.set(tenantId);
    }

    public static Long get() {
        return TENANT.get();
    }

    public static Long currentOrDefault() {
        Long id = TENANT.get();
        return id == null ? DEFAULT_TENANT_ID : id;
    }

    public static void setUserId(Long userId) {
        if (userId != null) {
            USER.set(userId);
        }
    }

    public static Long currentUserId() {
        return USER.get();
    }

    public static boolean isPlatform() {
        return SCOPE_PLATFORM.equals(SCOPE.get());
    }

    public static void setScope(String scope) {
        SCOPE.set(scope);
    }

    public static String getScope() {
        return SCOPE.get();
    }

    /** 当前线程是否处于「忽略租户隔离」状态 */
    public static boolean isIgnored() {
        return Boolean.TRUE.equals(IGNORE.get());
    }

    /**
     * 忽略租户隔离执行（跨租户查询：车场编码找租户、平台看板、登录查账号等）
     */
    public static <T> T executeWithout(Supplier<T> supplier) {
        Boolean old = IGNORE.get();
        IGNORE.set(Boolean.TRUE);
        try {
            return supplier.get();
        } finally {
            IGNORE.set(old);
        }
    }

    public static void runWithout(Runnable runnable) {
        executeWithout(() -> {
            runnable.run();
            return null;
        });
    }

    /**
     * 在某租户下执行（定时任务、WebSocket 广播用）
     */
    public static <T> T executeAs(Long tenantId, Supplier<T> supplier) {
        Long old = TENANT.get();
        TENANT.set(tenantId == null ? DEFAULT_TENANT_ID : tenantId);
        try {
            return supplier.get();
        } finally {
            if (old == null) {
                TENANT.remove();
            } else {
                TENANT.set(old);
            }
        }
    }

    public static void clear() {
        TENANT.remove();
        USER.remove();
        SCOPE.remove();
        IGNORE.remove();
    }
}

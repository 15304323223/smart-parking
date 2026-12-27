package com.rhzl.parking.config;

import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.common.util.TokenUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 租户上下文过滤器：整个请求生命周期内确定「当前租户」。
 * <p>
 * 解析优先级：
 * 1. token 里带的租户（登录时签发，普通租户管理员固定自己的租户）
 * 2. 平台运营（role=PLATFORM）可以用请求头 X-Tenant-Id 显式切换租户
 * 3. 无 token 的匿名入口（设备上报 / 小程序 / 大屏）用 X-Tenant-Id 或 ?tenantId= 指定
 * 4. 都没有时留空，SQL 层兜底租户 1
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantFilter extends OncePerRequestFilter {

    public static final String TENANT_HEADER = "X-Tenant-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            TenantContext.clear();
            resolve(request);
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private void resolve(HttpServletRequest request) {
        String header = request.getHeader(TENANT_HEADER);
        if (!StringUtils.hasText(header)) {
            header = request.getParameter("tenantId");
        }
        TokenUtil.Session session = TokenUtil.parseSession(readToken(request));
        if (session != null) {
            TenantContext.setScope(session.scope());
            TenantContext.setUserId(session.userId());
            if (session.isPlatform()) {
                // 平台运营可以切到任意租户；不切时停留在 token 里的默认租户
                Long switched = parse(header);
                TenantContext.set(switched != null ? switched : session.tenantId());
            } else {
                // 普通租户管理员：以 token 为准，忽略请求头，防止越权访问其他租户
                TenantContext.set(session.tenantId());
            }
            return;
        }
        Long anonymous = parse(header);
        if (anonymous != null) {
            TenantContext.set(anonymous);
        }
    }

    private String readToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (!StringUtils.hasText(token)) {
            token = request.getHeader("token");
        }
        return token;
    }

    private Long parse(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            long id = Long.parseLong(value.trim());
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

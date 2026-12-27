package com.rhzl.parking.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.common.util.TokenUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 登录拦截器：校验 Authorization / token 请求头
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private static final List<String> WHITE_LIST = List.of(
            "/api/auth/login",
            "/api/tenant/public-options",
            "/api/tenant/login-tenant",
            "/api/platform/public-config",
            "/api/mini/**",
            "/api/device/entry/report",
            "/api/device/exit/report",
            "/api/device/heartbeat",
            "/api/stat/screen",
            "/api/stat/weather",
            "/ws/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/doc.html",
            "/error"
    );

    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        if (WHITE_LIST.stream().anyMatch(pattern -> MATCHER.match(pattern, path))) {
            return true;
        }
        String token = request.getHeader("Authorization");
        if (!StringUtils.hasText(token)) {
            token = request.getHeader("token");
        }
        if (TokenUtil.parse(token) != null) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(R.UNAUTHORIZED, "登录已失效，请重新登录")));
        return false;
    }
}

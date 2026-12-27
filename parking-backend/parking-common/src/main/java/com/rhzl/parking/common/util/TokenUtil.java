package com.rhzl.parking.common.util;

import com.rhzl.parking.common.tenant.TenantContext;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 轻量 Token 工具：HMAC-SHA256 签名，无第三方依赖。
 * <p>
 * 多租户版本：token 的 subject 里直接编码「用户ID:租户ID:身份」，
 * 这样每个请求不用再查一次用户表就能确定租户，签名保证不可篡改。
 * 生产环境可替换为 JWT / Spring Security / Sa-Token，前端调用方式不变。
 */
public final class TokenUtil {

    private static final String SECRET = "smart-parking-demo-secret-2026";
    private static final String ALGORITHM = "HmacSHA256";
    private static final String SEP = ":";

    private TokenUtil() {
    }

    /**
     * 生成带租户的 token，有效期默认 12 小时
     */
    public static String create(Long userId, Long tenantId, String scope) {
        return create(subject(userId, tenantId, scope), 12 * 60 * 60 * 1000L);
    }

    /**
     * 生成 token（兼容老调用：subject 原样写入）
     */
    public static String create(String subject) {
        return create(subject, 12 * 60 * 60 * 1000L);
    }

    public static String create(String subject, long expireMillis) {
        long expireAt = System.currentTimeMillis() + expireMillis;
        String payload = subject + "|" + expireAt;
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encoded + "." + sign(encoded);
    }

    /**
     * 校验 token，返回 subject；无效或过期返回 null
     */
    public static String parse(String token) {
        return parseSubject(token);
    }

    /**
     * 解析 token 中的租户信息；老 token 或车主端 token 视为租户上下文未知（tenantId 为 null）
     */
    public static Session parseSession(String token) {
        String subject = parseSubject(token);
        if (subject == null) {
            return null;
        }
        String[] parts = subject.split(SEP);
        if (parts.length == 3 && parts[0].matches("\\d+") && parts[1].matches("\\d+")) {
            return new Session(Long.parseLong(parts[0]), Long.parseLong(parts[1]), parts[2], subject);
        }
        return new Session(null, null, TenantContext.SCOPE_TENANT, subject);
    }

    private static String parseSubject(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String value = token.startsWith("Bearer ") ? token.substring(7).trim() : token.trim();
        String[] parts = value.split("\\.");
        if (parts.length != 2) {
            return null;
        }
        if (!sign(parts[0]).equals(parts[1])) {
            return null;
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        String[] fields = payload.split("\\|", -1);
        if (fields.length != 2) {
            return null;
        }
        try {
            if (Long.parseLong(fields[1]) < System.currentTimeMillis()) {
                return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return fields[0];
    }

    private static String subject(Long userId, Long tenantId, String scope) {
        return (userId == null ? 0 : userId) + SEP
                + (tenantId == null ? TenantContext.DEFAULT_TENANT_ID : tenantId) + SEP
                + (scope == null ? TenantContext.SCOPE_TENANT : scope);
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } catch (Exception e) {
            throw new IllegalStateException("token 签名失败", e);
        }
    }

    /**
     * token 中的会话信息
     */
    public record Session(Long userId, Long tenantId, String scope, String subject) {

        public boolean isPlatform() {
            return TenantContext.SCOPE_PLATFORM.equalsIgnoreCase(scope);
        }
    }
}

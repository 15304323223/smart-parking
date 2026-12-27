package com.rhzl.parking.api.dto;

import lombok.Data;

/**
 * 登录结果：带上租户信息，前端据此显示租户徽标、拼请求头
 */
@Data
public class LoginResult {

    private String token;
    private String username;
    private String realName;
    private String role;
    /** PLATFORM=平台运营（可切换租户），ADMIN=租户管理员 */
    private Long tenantId;
    private String tenantCode;
    private String tenantName;

    public static LoginResult of(String token, String username, String realName, String role) {
        LoginResult result = new LoginResult();
        result.setToken(token);
        result.setUsername(username);
        result.setRealName(realName);
        result.setRole(role);
        return result;
    }
}

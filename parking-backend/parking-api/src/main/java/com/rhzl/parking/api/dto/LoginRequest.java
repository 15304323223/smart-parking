package com.rhzl.parking.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 运营后台登录入参
 */
@Data
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    /** 租户编码（多租户）：普通租户必填；平台运营可不填，登录后进入默认租户 */
    private String tenantCode;
}

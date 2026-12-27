package com.rhzl.parking.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 车主端微信登录 / 车牌绑定入参
 */
@Data
public class PlateLoginRequest {

    @NotBlank(message = "车牌号不能为空")
    private String plateNo;

    /** 微信 code，真实项目用 code2Session 换取 openid，这里仅预留 */
    private String wxCode;
}

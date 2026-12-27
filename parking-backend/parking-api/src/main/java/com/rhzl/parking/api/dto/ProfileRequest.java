package com.rhzl.parking.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 当前登录人修改自己的基本资料
 */
@Data
public class ProfileRequest {

    @NotBlank(message = "姓名不能为空")
    @Size(max = 32, message = "姓名最长 32 个字符")
    private String realName;
}

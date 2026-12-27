package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 运营后台账号：0=平台运营（可跨租户），>0=某租户的管理员
 */
@Data
@TableName("sys_user")
public class SysUser {

    public static final String ROLE_PLATFORM = "PLATFORM";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_STAFF = "STAFF";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tenantId;
    private String username;
    private String password;
    private String realName;
    private String role;
    /** 1=启用 0=停用（停用后无法登录） */
    private Integer status;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}

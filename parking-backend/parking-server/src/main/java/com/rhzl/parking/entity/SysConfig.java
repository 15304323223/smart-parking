package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统配置（平台级，无租户维度）：平台命名、登录地址基址等，只有超级管理员可改
 */
@Data
@TableName("sys_config")
public class SysConfig {

    /** 平台名称 */
    public static final String PLATFORM_NAME = "platform_name";
    /** 平台副标题 */
    public static final String PLATFORM_SUBTITLE = "platform_subtitle";
    /** 登录地址基址（生成各租户登录链接用） */
    public static final String LOGIN_BASE_URL = "login_base_url";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String configKey;
    private String configValue;
    private String remark;
    private LocalDateTime updateTime;
}

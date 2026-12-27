package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 租户（运营方）：一个租户 = 一家停车运营公司，下面可以有多个车场
 */
@Data
@TableName("tenant")
public class Tenant {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录用编码，如 T001 */
    private String tenantCode;
    private String tenantName;
    private String contact;
    private String phone;
    /** 1 启用 0 停用 */
    private Integer status;
    private LocalDate expireDate;
    /** 登录短链标识，如 hongqiao（/#/login?path=hongqiao 直达本租户） */
    private String loginPath;
    /** 独立登录域名，如 t001.parking.com */
    private String loginDomain;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // ===== 以下为新建租户时一并创建管理员用的入参，不落库 =====
    @TableField(exist = false)
    private String adminUsername;
    @TableField(exist = false)
    private String adminPassword;
    @TableField(exist = false)
    private String adminRealName;
}

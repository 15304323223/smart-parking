package com.rhzl.parking.api.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 租户列表 / 详情（平台运营看板用，带用量统计）
 */
@Data
public class TenantDTO {

    private Long id;
    private String tenantCode;
    private String tenantName;
    private String contact;
    private String phone;
    private Integer status;
    private LocalDate expireDate;
    /** 登录短链标识 */
    private String loginPath;
    /** 独立登录域名 */
    private String loginDomain;
    /** 管理员账号状态 1 启用 0 停用 */
    private Integer adminStatus;
    private String remark;
    private LocalDateTime createTime;

    /** 车场数 */
    private Long lotCount;
    /** 车位总数 */
    private Long spaceCount;
    /** 在租账号数 */
    private Long userCount;
    /** 今日收入 */
    private BigDecimal todayRevenue;
    /** 租户管理员账号 ID */
    private Long adminId;
    /** 租户管理员登录名 */
    private String adminUsername;
}

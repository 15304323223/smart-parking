-- 智慧停车 建表脚本（MySQL 8+，多租户版，幂等可重复执行）
-- 隔离方式：共享库共享表 + tenant_id 列，由 MyBatis-Plus TenantLineInnerInterceptor 自动拼条件

CREATE TABLE IF NOT EXISTS tenant
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_code VARCHAR(32)  NOT NULL COMMENT '租户编码（登录时使用）',
    tenant_name VARCHAR(64)  NOT NULL COMMENT '租户名称',
    contact     VARCHAR(64) COMMENT '联系人',
    phone       VARCHAR(32) COMMENT '联系电话',
    status      TINYINT DEFAULT 1 COMMENT '1启用 0停用',
    expire_date DATE COMMENT '服务到期日',
    login_path  VARCHAR(64) COMMENT '登录短链标识，如 hongqiao（?path=hongqiao 直达本租户）',
    login_domain VARCHAR(128) COMMENT '独立登录域名，如 t001.parking.com（部署到独立域名时用）',
    remark      VARCHAR(255),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_code (tenant_code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='租户（运营方）';

-- 账号表不参与自动租户过滤（登录时还没有租户上下文，按 tenant_id + username 精确匹配）
CREATE TABLE IF NOT EXISTS sys_user
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '所属租户，0=平台运营',
    username    VARCHAR(64)  NOT NULL COMMENT '登录账号（全平台唯一，登录靠它定位停车场）',
    password    VARCHAR(128) NOT NULL COMMENT '密码（演示用明文，生产请加密）',
    real_name   VARCHAR(64) COMMENT '姓名',
    role        VARCHAR(32) COMMENT 'PLATFORM=平台运营 ADMIN=租户管理员 STAFF=普通操作员',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='运营后台账号';

CREATE TABLE IF NOT EXISTS sys_config
(
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key   VARCHAR(64)  NOT NULL COMMENT '配置键',
    config_value VARCHAR(512) COMMENT '配置值',
    remark       VARCHAR(255) COMMENT '说明',
    update_time  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_config_key (config_key)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='系统配置（平台运营维护，无租户维度）';

CREATE TABLE IF NOT EXISTS park_lot
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id   BIGINT       NOT NULL DEFAULT 1 COMMENT '租户ID',
    lot_code    VARCHAR(32)  NOT NULL COMMENT '车场编码',
    lot_name    VARCHAR(128) NOT NULL COMMENT '车场名称',
    address     VARCHAR(255) COMMENT '地址',
    lng         DECIMAL(10, 6) COMMENT '经度',
    lat         DECIMAL(10, 6) COMMENT '纬度',
    total_space INT DEFAULT 0 COMMENT '总车位',
    free_space  INT DEFAULT 0 COMMENT '剩余车位',
    status      TINYINT DEFAULT 1 COMMENT '1营业 0停业',
    open_time   VARCHAR(16) COMMENT '开始营业时间',
    close_time  VARCHAR(16) COMMENT '结束营业时间',
    remark      VARCHAR(255),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_lot_code (tenant_id, lot_code),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='停车场';

CREATE TABLE IF NOT EXISTS park_area
(
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID',
    lot_id    BIGINT NOT NULL COMMENT '车场ID',
    area_name VARCHAR(64) COMMENT '区域名称',
    floor_no  INT COMMENT '楼层',
    KEY idx_lot (lot_id),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='车场区域';

CREATE TABLE IF NOT EXISTS park_space
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id  BIGINT      NOT NULL DEFAULT 1 COMMENT '租户ID',
    lot_id     BIGINT      NOT NULL,
    area_id    BIGINT COMMENT '区域ID',
    space_no   VARCHAR(32) NOT NULL COMMENT '车位号',
    space_type TINYINT DEFAULT 1 COMMENT '1普通 2充电 3无障碍 4月租',
    status     TINYINT DEFAULT 0 COMMENT '0空闲 1占用 2维修',
    plate_no   VARCHAR(16) COMMENT '当前占用车牌',
    UNIQUE KEY uk_lot_space (lot_id, space_no),
    KEY idx_plate (lot_id, plate_no),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='车位';

CREATE TABLE IF NOT EXISTS vehicle
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id   BIGINT      NOT NULL DEFAULT 1 COMMENT '租户ID',
    plate_no    VARCHAR(16) NOT NULL COMMENT '车牌号',
    plate_color VARCHAR(16) COMMENT '车牌颜色',
    owner_name  VARCHAR(64) COMMENT '车主',
    phone       VARCHAR(32),
    vtype       TINYINT DEFAULT 1 COMMENT '1普通 2月租 3免费',
    status      TINYINT DEFAULT 1 COMMENT '1正常 0禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_plate (tenant_id, plate_no),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='车辆档案';

CREATE TABLE IF NOT EXISTS parking_record
(
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id     BIGINT      NOT NULL DEFAULT 1 COMMENT '租户ID',
    lot_id        BIGINT      NOT NULL,
    plate_no      VARCHAR(16) NOT NULL,
    entry_time    DATETIME    NOT NULL COMMENT '入场时间',
    entry_channel VARCHAR(64) COMMENT '入口通道',
    entry_image   VARCHAR(255) COMMENT '入场抓拍',
    exit_time     DATETIME COMMENT '出场时间',
    exit_channel  VARCHAR(64) COMMENT '出口通道',
    status        TINYINT DEFAULT 0 COMMENT '0在场 1已出场',
    active_flag   TINYINT DEFAULT 1 COMMENT '在场占位=1，出场置NULL，配合唯一索引防重复入场',
    order_no      VARCHAR(40),
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_plate_active (tenant_id, plate_no, active_flag),
    KEY idx_lot_status (lot_id, status),
    KEY idx_entry_time (entry_time),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='停车记录';

CREATE TABLE IF NOT EXISTS parking_order
(
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id         BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no          VARCHAR(40) NOT NULL,
    record_id         BIGINT COMMENT '停车记录ID',
    lot_id            BIGINT,
    plate_no          VARCHAR(16),
    entry_time        DATETIME,
    exit_time         DATETIME,
    duration_minutes  INT DEFAULT 0,
    receivable_amount DECIMAL(10, 2) DEFAULT 0 COMMENT '应收',
    discount_amount   DECIMAL(10, 2) DEFAULT 0 COMMENT '优惠',
    paid_amount       DECIMAL(10, 2) DEFAULT 0 COMMENT '实收',
    status            TINYINT DEFAULT 0 COMMENT '0待支付 1已支付 2已关闭 3已退款',
    pay_type          VARCHAR(16) COMMENT '支付方式',
    pay_time          DATETIME,
    create_time       DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_plate (plate_no),
    KEY idx_status (status),
    KEY idx_pay_time (pay_time),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='停车订单';

CREATE TABLE IF NOT EXISTS billing_rule
(
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id          BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID',
    lot_id             BIGINT NOT NULL,
    free_minutes       INT DEFAULT 15 COMMENT '免费分钟数',
    base_minutes       INT DEFAULT 60 COMMENT '首段分钟数',
    base_price         DECIMAL(10, 2) DEFAULT 5.00 COMMENT '首段价格',
    extra_unit_minutes INT DEFAULT 60 COMMENT '续费单位分钟',
    extra_unit_price   DECIMAL(10, 2) DEFAULT 2.00 COMMENT '续费单位价格',
    daily_cap          DECIMAL(10, 2) DEFAULT 50.00 COMMENT '24小时封顶',
    enabled            TINYINT DEFAULT 1,
    create_time        DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_lot (lot_id),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='计费规则';

CREATE TABLE IF NOT EXISTS device
(
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id      BIGINT      NOT NULL DEFAULT 1 COMMENT '租户ID',
    device_code    VARCHAR(64) NOT NULL COMMENT '设备编码',
    device_name    VARCHAR(64) COMMENT '设备名称',
    lot_id         BIGINT COMMENT '所属车场',
    direction      TINYINT DEFAULT 1 COMMENT '1入口 2出口',
    dtype          TINYINT DEFAULT 1 COMMENT '1相机 2道闸',
    status         TINYINT DEFAULT 1 COMMENT '1在线 0离线',
    last_heartbeat DATETIME COMMENT '最后心跳',
    UNIQUE KEY uk_tenant_device_code (tenant_id, device_code),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='设备';

CREATE TABLE IF NOT EXISTS gate_record
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id   BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID',
    device_code VARCHAR(64),
    lot_id      BIGINT,
    plate_no    VARCHAR(16),
    direction   TINYINT COMMENT '1入口 2出口',
    source      TINYINT COMMENT '1设备上报 2后台手工',
    result      TINYINT COMMENT '0失败 1成功',
    message     VARCHAR(255),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_lot_time (lot_id, create_time),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='开关闸记录';

CREATE TABLE IF NOT EXISTS monthly_card
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id   BIGINT      NOT NULL DEFAULT 1 COMMENT '租户ID',
    lot_id      BIGINT      NOT NULL COMMENT '车场ID',
    plate_no    VARCHAR(16) NOT NULL COMMENT '车牌号',
    start_date  DATE        NOT NULL COMMENT '生效日期',
    end_date    DATE        NOT NULL COMMENT '到期日期（含当天）',
    months      INT DEFAULT 1 COMMENT '本次购买月数',
    amount      DECIMAL(10, 2) DEFAULT 0 COMMENT '金额',
    status      TINYINT DEFAULT 1 COMMENT '1有效 0停用',
    remark      VARCHAR(255),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_plate_end (plate_no, end_date),
    KEY idx_lot (lot_id),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='月卡';

CREATE TABLE IF NOT EXISTS auto_pay_contract
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id   BIGINT      NOT NULL DEFAULT 1 COMMENT '租户ID',
    plate_no    VARCHAR(16) NOT NULL COMMENT '车牌号',
    channel     VARCHAR(16) DEFAULT 'WECHAT' COMMENT '签约渠道',
    status      TINYINT DEFAULT 1 COMMENT '1已签约 0已解约',
    sign_time   DATETIME COMMENT '签约时间',
    cancel_time DATETIME COMMENT '解约时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_plate (tenant_id, plate_no),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='无感支付签约';

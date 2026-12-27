# 智慧停车系统（前后端分离）

[![CI](https://github.com/15304323223/smart-parking/actions/workflows/ci.yml/badge.svg)](https://github.com/15304323223/smart-parking/actions/workflows/ci.yml)

一个可运行、可演示的智慧停车全栈项目：运营后台（Vue3）+ 后端多模块（Spring Boot 3）+ 车主端微信小程序 + 设备接入模块。

每次 push 到 `main` 会自动跑三个并行任务：后端 Maven 打包（JDK 17）、前端 Vite 构建（Node 20）、小程序页面完整性检查；后端 jar 与前端 dist 作为 artifact 保留 7 天。CI 还会比对两份 `schema.sql`，防止建表脚本改一处漏一处。

## 一、快速开始（3 步跑起来）

```bash
cd smart-parking
./deploy/start-all.sh
```

启动完成后：

| 入口 | 地址 | 账号 |
|---|---|---|
| 运营后台（租户 T001） | http://localhost:5173 | 租户编码 `T001` + admin / 123456 |
| 运营后台（租户 T002） | http://localhost:5173 | 租户编码 `T002` + t2admin / 123456 |
| 租户专属登录入口 | http://localhost:5173/#/login?path=t001 | 进去自动锁定该租户，不用手选编码 |
| 超级管理员（可切租户） | http://localhost:5173 | platform / 123456（租户编码留空，多「租户管理」「平台设置」菜单） |
| 后端接口 | http://localhost:8080 | — |
| 接口文档 | http://localhost:8080/swagger-ui.html | — |
| 车主端小程序 | `parking-miniapp` 用微信开发者工具打开 | 绑定任意车牌 |
| 实时余位大屏 | http://localhost:5173/#/screen?tenantId=1 | 免登录，可直接投屏（`tenantId` 切租户） |

> 只启动 MySQL：`docker compose -f deploy/docker-compose.yml up -d`
> MySQL 映射到 **3307**（避免占用本机已有的 3306），账号 root / root123456，库 `smart_parking`。
>
> ⚠️ 从「单租户版本」升级到多租户版本（v2）需要给所有业务表加 `tenant_id` 列并改唯一索引。
> 最省事的方式是重建演示库：`drop database smart_parking; create database smart_parking ...`，重启应用会自动建表并灌入 3 个租户的种子数据。

### 界面预览

| 运营概览 | 租户管理（平台视角） |
|---|---|
| ![运营概览](docs/后台概览.png) | ![租户管理](docs/租户管理.png) |
| **平台设置（平台命名 + 登录地址）** | **租户专属登录入口（?path=t002）** |
| ![平台设置](docs/平台设置.png) | ![专属登录](docs/租户专属登录.png) |
| **租户管理员后台（只有本租户菜单）** | **账号管理（当前租户）** |
| ![租户管理员](docs/租户管理员后台.png) | ![账号管理](docs/账号管理.png) |
| **实时余位大屏（T001）** | **同一套大屏切到 T002** |
| ![大屏](docs/实时余位大屏.png) | ![T002 大屏](docs/大屏-多租户T002.png) |
| **设备与道闸（统计条 + 模拟道闸 + 设备清单 + 开闸流水）** | **账号设置（自助改姓名 / 改密码）** |
| ![设备与道闸](docs/设备与道闸.png) | ![账号设置](docs/账号设置.png) |
| **停车订单（进出场合一列、金额等宽、状态胶囊）** | **车场管理（车位概览 + 车位/状态胶囊）** |
| ![停车订单](docs/停车订单.png) | ![车场管理](docs/车场管理.png) |
| **登录页（左品牌卖点 + 右登录表单）** | **租户专属登录入口（锁定本场账号）** |
| ![登录页](docs/登录页.png) | ![租户专属登录](docs/租户专属登录.png) |

## 二、目录结构

```
smart-parking/
├── parking-backend/               # 后端父工程（Spring Boot 3.2 / JDK 17）
│   ├── parking-common/            # 公共：R、分页、异常、Token/车牌工具、枚举
│   ├── parking-api/               # 对外契约：DTO + ParkingGatewayService 接口
│   ├── parking-server/            # 业务主模块：启动类、Controller、Service、Mapper、Entity
│   └── parking-device/            # 设备接入：相机上报、道闸开闸、开关闸流水
├── parking-admin-web/             # 运营后台（Vue3 + Vite + Element Plus + ECharts）
├── parking-miniapp/               # 车主端（原生微信小程序）
└── deploy/
    ├── docker-compose.yml         # MySQL 8
    ├── sql/schema.sql             # 建表脚本（随应用自动执行，也可手工导入）
    └── start-all.sh               # 一键启动
```

## 三、模块依赖（单向，无循环）

```
parking-common  ←  parking-api  ←  parking-device
                       ↑
                 parking-server （引入 device，打成单个可执行 jar）
```

- `parking-device` 只依赖 `parking-api` 的 `ParkingGatewayService` 契约，不依赖业务实现
- `parking-server` 实现契约并引入 `parking-device`，保证只有一个启动类和一套扫描
- 好处：设备接入以后要独立部署，只需把 `parking-api` 换成 Feign 客户端，业务代码不用改

## 四、多租户（SaaS）设计

一套代码给 N 家运营方用：每家是一个**租户**，车场、车位、订单、月卡、设备全部互相看不到。
隔离方式选的是 **共享库 + 共享表 + `tenant_id` 列**（中小 SaaS 最常用：改造成本低、升级只需一套库）。

### 4.1 三个种子租户

| 租户编码 | 租户名称 | 车场 | 车位 | 管理员 |
|---|---|---|---|---|
| T001 | 虹桥枢纽停车运营有限公司 | 虹桥枢纽智慧停车场（LOT001） | 60 | admin / 123456 |
| T002 | 浦东机场停车服务有限公司 | 浦东机场 T2 停车场（LOT002） | 40 | t2admin / 123456 |
| T003 | 徐家汇商圈停车管理有限公司 | 徐家汇商圈停车场（LOT003） | 30 | t3admin / 123456 |
| —（平台） | 平台运营方 | 看全部 | 130 | platform / 123456 |

> 演示环境里的 **T004（张江科学城停车服务有限公司）** 是通过「租户管理 → 新建租户」创建出来的，用来演示「新租户 = 空车场、只能看到自己的空数据」；不需要时可以在租户管理页停用。

### 4.2 五层是怎么串起来的

```
① 登录：tenantCode + username + password
        ↓ 签发 token（HMAC 签名，subject = 用户ID:租户ID:身份）
② TenantFilter（最高优先级 Filter）：解析 token / 请求头 → TenantContext（ThreadLocal）
        ↓
③ TenantLineInnerInterceptor：所有 SQL 自动追加 tenant_id = ?，insert 自动补列
        ↓
④ Service / Mapper：业务代码里没有一行 tenant_id 判断
        ↓
⑤ 请求结束 finally 清理 ThreadLocal（线程池复用不会串租户）
```

关键类：

| 类 | 位置 | 职责 |
|---|---|---|
| `TenantContext` | parking-common | ThreadLocal 上下文 + `executeWithout`（跨租户）/ `executeAs`（切到某租户） |
| `TenantFilter` | parking-server/config | 解析租户，最高优先级，`finally` 清理 |
| `TenantLineInnerInterceptor` | MybatisPlusConfig | 自动拼 `tenant_id`，忽略 `tenant`、`sys_user` 两张表 |
| `LotRouter` | service | 车场编码 → 反查所属租户并绑定上下文 |
| `TenantService` | service | 平台视角的租户 CRUD + 用量统计（唯一允许跨租户查询的地方） |

### 4.3 几个容易踩的坑（都已经处理）

1. **登录时还没有租户上下文**：`sys_user` 放进 `ignoreTable`，登录按 `tenant_id + username` 精确匹配；账号唯一键改成 `uk_tenant_username(tenant_id, username)`，不同租户可以同名账号。
2. **唯一索引必须带租户**：`uk_plate_active → uk_tenant_plate_active(tenant_id, plate_no, active_flag)`、`vehicle / auto_pay_contract / device / park_lot` 同理，否则 A 租户的车牌会把 B 租户拦在建表这一步。
3. **设备上报 / 小程序 / 大屏没有 token**：靠**车场编码**（全局唯一）反查租户，`LotRouter.bind(lotCode)` 查到后立刻 `TenantContext.set(tenantId)`，后面的车位、订单查询才在租户内。
4. **防越权**：普通租户管理员即使手工加 `X-Tenant-Id: 1` 也无效 —— Filter 只认 token 里固化的租户；只有 token 里 `scope=PLATFORM` 才允许请求头覆盖，`/api/tenant/**` 会二次校验（返回 403）。
5. **WebSocket 也要隔离**：连接地址带 `?tenantId=2`，session 绑定租户，推送时按 `TenantContext.executeAs` 各自组装数据，不会把 A 租户的余位推给 B 租户的大屏。
6. **定时任务 / 事务**：`@Scheduled` 线程没有请求上下文，用 `executeAs` 显式指定；事务内绑定租户必须在**第一条 SQL 之前**（本项目在 `entry/exit` 入口就 bind）。

### 4.4 换成物理隔离怎么做

`TenantLineHandler` 只决定 SQL；如果要「大租户独立库」，把 `getTenantId()` 换成动态数据源路由（`AbstractRoutingDataSource` + `@DS`），或者按租户拆 schema，业务代码同样不用改。

### 4.5 三级角色与账号体系

「超级管理员 → 租户管理员 → 操作员」，层层往下单向管理，谁也不能越级：

| 层级 | 账号 | 能看到什么 | 能做什么 |
|---|---|---|---|
| 超级管理员 | `role = PLATFORM`（tenant_id = 0） | 全部租户 | 建租户、启停租户、配平台名称与登录地址、重置/启停任一租户的管理员账号、切到任意租户看数据 |
| 租户管理员 | `role = ADMIN` | 只有自己租户 | 在本租户内建账号（操作员/管理员）、管车场、计费、月卡、订单、设备 |
| 租户操作员 | `role = STAFF` | 只有自己租户 | 日常业务（手工出入场、收费、月卡），进不了「账号管理」「租户管理」「平台设置」 |

对应的菜单差异（前端按 `parking_role` 控制显隐，后端再拦一次）：

| 菜单 | 超级管理员 | 租户管理员 | 操作员 |
|---|---|---|---|
| 运营概览 / 车场 / 订单 / 月卡 / 无感支付 / 设备 | ✅ | ✅ | ✅ |
| 账号管理 | ✅（管理当前切到的租户） | ✅ | ❌ |
| 租户管理 | ✅ | ❌ | ❌ |
| 平台设置 | ✅ | ❌ | ❌ |

两条链路：

1. **平台建租户时顺带建管理员**：新建租户填「管理员账号 / 初始密码 / 管理员姓名」（留空则自动 `租户编码小写 + admin`、密码 `123456`），保存时在同一个事务里 `insert tenant` + `insert sys_user(tenant_id=新租户, role=ADMIN)`，**新租户建完就能登录**，不用再手工入库。
2. **租户内部再开账号**：租户管理员进「账号管理」加岗亭操作员，可以改姓名 / 角色 / 启停 / 重置密码 / 删除。

三条硬约束（后端 `SysUserService` 里都做了）：

- **`sys_user` 在租户插件的忽略表里**（登录要查账号表，不能自动过滤），所以账号相关 SQL **必须显式带 `tenant_id`**，否则会看到别的租户的账号；
- **越权防护**：所有按 id 操作的接口都用 `loadInTenant(id)` 校验「这个账号是否属于当前租户」，用别的租户的 id 直接返回 404；平台账号不允许在这里改；
- **不能把自己锁在门外**：不能停用/删除当前登录账号；删除管理员时校验该租户至少还剩一个管理员。

### 4.6 平台命名与租户登录地址

超级管理员在「平台设置」里维护三样东西，落库在 `sys_config`（无租户维度，已加入租户插件忽略表）：

| 配置键 | 作用 | 生效位置 |
|---|---|---|
| `platform_name` | 平台名称 | 登录页标题、侧边栏 logo、浏览器标题 |
| `platform_subtitle` | 平台副标题 | 登录页副标题 |
| `login_base_url` | 登录地址基址 | 生成各租户登录链接（部署后改成真实域名） |

每个租户还有自己的登录入口，存在 `tenant` 表：

| 字段 | 例子 | 说明 |
|---|---|---|
| `login_path` | `t001` | 登录短链，`/#/login?path=t001` 直达该租户；新建租户默认取租户编码小写 |
| `login_domain` | `t001.parking.com` | 独立域名，部署到该域名后访问首页即自动锁定租户 |

登录页支持三种入口，命中后**自动选中并锁定**租户下拉（页面上会显示「已进入 XX 公司专属登录页」）：

```
http://localhost:5173/#/login?path=t001       # 短链
http://localhost:5173/#/login?tenant=T001     # 租户编码
https://t001.parking.com/                     # 独立域名（按 host 匹配 login_domain）
```

识别走免登录接口 `/api/tenant/login-tenant?path=|tenant=|domain=`：按编码 → 短链 → 域名依次匹配，命中后回传租户信息；租户已停用会直接提示「该租户已停用，请联系平台运营」。

超级管理员对管理员账号能做的四件事（都在「租户管理 → 更多」里）：**重置密码 / 停用管理员账号 / 启用管理员账号 / 停用整个租户**。停用管理员只是让人登不进来，租户的车场、订单、设备数据都不受影响。

### 4.7 账号即入口：登录不用选停车场

登录页只有「账号 + 密码」两个框。原因是**账号全平台唯一**（`sys_user` 上的 `uk_username`），
拿到账号就知道他属于哪个停车场，不需要人再选一次。

登录的判定顺序（`AuthService.login`）：

| 步骤 | 处理 | 结果 |
|---|---|---|
| 1 | 账号里带 `@`（如 `admin@T002`） | 拆成「账号 + 停车场编码」，限定在该场校验 |
| 2 | 专属入口 `?path=t001` 带了 tenantCode | 限定在该停车场内查账号（超级管理员账号除外） |
| 3 | 都没带 | 全库按账号查（账号唯一，正常命中 1 条） |
| 4 | 命中的密码不符 | 401「账号或密码错误」，不区分账号错还是密码错 |
| 5 | 命中多条且密码相同（历史脏数据） | 400 提示改用 `账号@租户编码` 登录 |
| 6 | 账号 status=0 / 停车场停用 | 401 分别提示账号停用、停车场停用 |

对应三种登录写法，效果一样：

```
t2admin / 123456            → 自动进 T002 浦东机场
t2admin@T002 / 123456       → 显式指定，同名账号时用
/#/login?path=t002 + 账号   → 从该场专属入口进，锁定 T002
```

配套的约束：租户管理员在本场内建账号时，**不能和其他停车场重名**（后端全局查重，提示「已被其他停车场占用，请换一个」），
否则登录就无法唯一确定停车场了。新建租户时管理员账号默认 `租户编码小写 + admin`，天然全局唯一。

## 五、核心业务链路

```
入场：相机上报 → 车牌标准化 → 判重幂等 → 分配空闲车位（条件更新）→ 余位 -1
      → 写 parking_record（active_flag=1）→ 发 VehicleEntryEvent → 抬杆

出场：相机上报 → 查在场记录 → 计算时长 → 免费判定（月卡有效 > 内部免费车 > 免费时长内）→
      免费 → 直接放行
      否则 → 生成 parking_order（待支付）→ 若已签约无感支付则自动扣款并直接开闸
                                      → 否则不开闸，等车主缴费

支付：模拟支付 → 订单状态机（0→1，条件更新保证幂等）→ 放行 → 释放车位 → 余位 +1 → 发 VehicleExitEvent
```

### 月卡（`monthly_card` 表）

- 有效期语义：`start_date <= 今天 <= end_date` 且 `status=1`，到期当天仍然有效
- 办理：首张从今天起算，`end_date = 今天 + months - 1 天`
- 续费：已有有效卡时在 `end_date` 上 `+months` 顺延，不产生新记录，金额累加
- 出场：命中年卡直接免费放行，消息「月卡有效，直接放行」，不生成订单
- 停用：`status=0`，出场恢复按计费规则收费

### 无感支付（`auto_pay_contract` 表）

- 签约：`plate_no` 唯一，`status=1` 生效；已存在记录则复用并重置为生效（可反复签约/解约）
- 出场：先生成待支付订单，再判断是否签约，命中则调用 `orderService.pay(orderNo, "AUTO_PAY")` 自动扣款并开闸
- 返回：`needPay=false`、`openGate=true`、消息「无感支付成功，扣款 ¥x，闸机已开」
- 幂等：扣款复用订单的条件更新（`where order_no=? and status=0`），重复回调不会重复扣款

### 实时余位大屏（WebSocket）

- 端点：`ws://127.0.0.1:8080/ws/parking`，前端经 Vite 代理 `/ws` 转发，无需写死后端端口
- 连接即推一次全量；之后 `@Scheduled` 每 3 秒推送（可配 `parking.screen.push-interval-ms`）
- 出入场事件（`VehicleEntryEvent` / `VehicleExitEvent`）触发即时推送，余位变化肉眼可见
- 断线：5 秒后自动重连，同时降级为 5 秒轮询 `GET /api/stat/screen` 兜底
- 大屏页 `#/screen` 免登录，可直接投屏；后台侧边栏「打开余位大屏」新窗口打开
- 大屏左上角展示当天日期/时间与实况天气；天气由后端 `WeatherService` 每 10 分钟拉取一次 Open-Meteo（免 Key）并缓存，接口只读缓存，第三方不可用时不报错、沿用上次数据；坐标在 `WeatherService` 里改（当前上海人民广场 31.2304/121.4737）

### 计费规则（可配置，`billing_rule` 表）

- 入场后 `freeMinutes` 免费（默认 15 分钟）
- 超出后首 `baseMinutes` 收 `basePrice`（默认 60 分钟 5 元）
- 之后每 `extraUnitMinutes`（不足一单位按一单位）收 `extraUnitPrice`（默认 2 元/小时）
- 每满 24 小时为一个周期，单周期封顶 `dailyCap`（默认 50 元），跨天累加

示例：停 3 小时 = 5 + 2×2 = **9 元**；停 90 分钟 = 5 + 2 = **7 元**。

## 六、关键技术点（面试/汇报可直接讲）

1. **余位不超卖**：`update park_lot set free_space = free_space - 1 where id = ? and free_space > 0`，条件更新天然并发安全
2. **车位不重复占用**：`update park_space set status=1, plate_no=? where id=? and status=0`，失败即重试
3. **重复入场幂等**：唯一索引 `uk_tenant_plate_active(tenant_id, plate_no, active_flag)`，在场时 `active_flag=1`，出场置 `NULL`，同一车牌只可能有 1 条在场记录
4. **支付幂等**：`update ... where order_no=? and status=0`，重复回调返回"已支付"并直接放行
5. **订单状态机**：0 待支付 / 1 已支付 / 2 已关闭 / 3 已退款，所有流转都带旧状态条件
6. **事件解耦**：入场/出场发布 Spring Event，`@Async` 消费（通知、统计），将来换 RabbitMQ 只改发布者和监听器
7. **规则引擎**：计费规则落库 + 策略计算，换价改配置不改代码
8. **金额精度**：金额统一 `BigDecimal` + `decimal(10,2)`，按分钟向上取整
9. **WebSocket 推送**：`TextWebSocketHandler` + 会话集合，连接即推全量、定时推增量、事件即时推，前端带自动重连与轮询降级
10. **多租户零侵入**：`TenantLineInnerInterceptor` 在 SQL 层拼 `tenant_id`，Service 里看不到租户参数，新增业务表只要带 `tenant_id` 列就自动隔离
11. **租户上下文不串号**：ThreadLocal + Filter `finally` 清理；定时任务/WS 广播用 `executeAs(tenantId, ...)` 显式指定
12. **防越权**：租户固化在签名 token 里，请求头只对 `PLATFORM` 身份生效，`/api/tenant/**` 二次校验
13. **一个登录页服务 N 个租户入口**：`?path=` 短链 / `?tenant=` 编码 / 独立域名三种入口都落到同一个登录页，识别到租户后锁定下拉、隐藏平台入口，租户管理员无法从专属页登录其他租户
14. **账号与租户的两级隔离**：`sys_user` 因为登录要先查表而放进 `ignoreTable`，所以账号接口全部显式带 `tenant_id`，按 id 操作前先校验「账号是否属于当前租户」（越权返回 404）；停用/删除前校验不能操作自己、且租户至少留一个管理员
15. **右上角就是「我是谁、我在哪个场」**：顶栏右侧是一枚用户胶囊（姓名首字头像 + 姓名 + 角色标签 + 所属停车场编码与名称），超级管理员是紫色系头像+「超级管理员」标签，租户管理员是蓝色系+「租户管理员」标签，左侧边栏只留品牌 logo（车场名只出现在右上角胶囊里，避免同一信息重复两处），超管的切换租户下拉也在顶栏
16. **账号设置是自助的，不经过管理员**：右上角用户胶囊点开 → 账号设置，能改自己的姓名和密码；改密码必须校验旧密码、新旧不能相同，成功后强制清 token 重新登录（避免改完还拿旧会话）；账号名不可自改，它是全局唯一登录标识，忘了密码只能找上级管理员重置
17. **设备页的排版思路**：「1 条概览 + 左窄右宽」——顶部 4 个统计（设备总数 / 在线 / 离线 / 近期开闸）靠前端从列表算，不用新接口；左侧 8 栅格放模拟道闸（两个识别按钮等宽并排，结果用 alert 承接），右侧 16 栅格堆设备清单与开闸流水；表格 5 列装进 608px：把「方向」并进「结果」列（`入口 开闸`）省一列，时间列 `fixed="right"` 保证窄屏也可见
18. **表格不截断的做法**：窄表格（容器 940px 左右）先把每列的"最小可读宽度"加总，再决定合并哪些列——停车订单把「入场」「出场」合成一列上下两行（省 170px），8 列压到 904px；车场管理把「地址」改成 `min-width` 弹性列、其余定宽，合计 940px；两页统一 `stripe` 斑马纹 + `.pill` 状态胶囊 + 等宽字体显示订单号/车牌/时间/金额，操作列 `fixed="right"` 永远可见
19. **登录页的商业化排版**：左侧深色品牌区（平台名 + 一句价值主张 + 4 个能力卡片 + 车位示意装饰 + 版本号），右侧纯表单区（大标题 + 账号/密码 + 记住账号 + 忘记密码 tooltip + 渐变主按钮 + 页脚条款，不提供选择停车场，账号即入口）；窄屏 <900px 隐藏左区、顶部补一个小 logo；租户专属入口 `?path=` 时右区换成「员工登录」+ 租户徽标，并可一键切回平台入口
20. **免费判定优先级**：月卡有效 > 内部免费车（vtype=3）> 免费时长内，规则集中在一处，便于扩展优惠券/预约减免

## 七、接口清单

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | /api/auth/login | 后台登录（只填账号密码，自动定位停车场；也可写 账号@租户编码） | 否 |
| GET | /api/auth/profile | 我的账号资料（账号设置页） | 是 |
| PUT | /api/auth/profile | 修改我的姓名 | 是 |
| POST | /api/auth/password | 修改我的密码（校验旧密码） | 是 |
| GET | /api/tenant/public-options | 登录页租户下拉（只返回编码+名称） | 否 |
| GET | /api/tenant/login-tenant | 按 `?path=` / `?tenant=` / `?domain=` 定位租户 | 否 |
| GET | /api/platform/public-config | 平台名称 / 副标题（登录页用） | 否 |
| GET/POST | /api/platform/config | 读 / 写平台配置 | 是（超级管理员） |
| POST | /api/tenant/{id}/admin/status | 启用 / 停用租户管理员账号 | 是（超级管理员） |
| GET | /api/tenant/current | 当前租户信息 | 是 |
| GET | /api/tenant/options | 租户切换下拉 | 是 |
| GET | /api/tenant/list | 租户列表 + 车场/车位/账号/今日收入 | 是（平台） |
| POST/PUT | /api/tenant | 新建 / 修改租户 | 是（平台） |
| POST | /api/tenant/{id}/status | 启用 / 停用租户 | 是（平台） |
| POST | /api/tenant/{id}/admin/password | 重置租户管理员密码（同时启用账号） | 是（平台） |
| GET | /api/user/page | 当前租户账号分页 | 是（管理员） |
| POST/PUT | /api/user | 新建 / 修改账号（姓名·角色·启停） | 是（管理员） |
| POST | /api/user/{id}/password | 重置账号密码 | 是（管理员） |
| DELETE | /api/user/{id} | 删除账号（保留至少一个管理员） | 是（管理员） |
| GET | /api/stat/overview | 运营概览 | 是 |
| GET | /api/stat/screen | 大屏实时数据（轮询兜底） | 否 |
| GET | /api/stat/weather | 大屏天气（当前实况 + 今日温度区间） | 否 |
| GET | /api/card/page | 月卡分页 | 是 |
| POST | /api/card | 办理 / 续费月卡 | 是 |
| POST | /api/card/{id}/disable | 停用月卡 | 是 |
| GET | /api/card/check | 校验某车牌月卡是否有效 | 是 |
| GET | /api/autopay/page | 无感支付签约列表 | 是 |
| POST | /api/autopay/sign | 签约无感支付 | 是 |
| POST | /api/autopay/{plateNo}/cancel | 解约无感支付 | 是 |
| WS | /ws/parking?tenantId= | 余位大屏实时推送（按租户） | 否 |
| GET | /api/lot/list、/page、/{id} | 车场查询 | 是 |
| POST/PUT/DELETE | /api/lot | 车场维护 | 是 |
| GET | /api/lot/{id}/space-map | 车位平面图 | 是 |
| POST | /api/lot/{id}/spaces/generate | 批量生成车位 | 是 |
| GET | /api/record/on-site、/history | 在场/历史记录 | 是 |
| GET | /api/order/page | 订单分页 | 是 |
| POST | /api/order/{orderNo}/pay | 模拟支付 | 是 |
| POST | /api/order/{orderNo}/free-pass | 免单放行 | 是 |
| GET/PUT | /api/billing/{lotId} | 计费规则 | 是 |
| POST | /api/parking/entry、/exit | 后台手工出入场 | 是 |
| POST | /api/device/entry/report | 入口相机上报 | 否 |
| POST | /api/device/exit/report | 出口相机上报 | 否 |
| GET | /api/device/list、/gate-records | 设备与道闸记录 | 是 |
| POST | /api/mini/login | 车牌登录 | 否 |
| GET | /api/mini/info、/orders、/estimate | 车主端查询 | 否 |
| POST | /api/mini/pay | 小程序支付 | 否 |
| GET | /api/mini/card | 我的月卡 | 否 |
| POST | /api/mini/card/buy | 小程序办理 / 续费月卡 | 否 |
| POST | /api/mini/autopay/sign、/cancel | 小程序开通 / 关闭无感支付 | 否 |

## 八、演示脚本（不用硬件也能跑通）

1. 打开后台 → **设备与道闸** → 输入车牌 `沪A12345` → 点「入口识别 → 抬杆」
2. 想模拟长时间停车，改一下进场时间：
   ```bash
   docker exec parking-mysql mysql --default-character-set=utf8mb4 -uroot -proot123456 smart_parking \
     -e "update parking_record set entry_time=date_sub(now(), interval 180 minute) where tenant_id=1 and plate_no='沪A12345' and active_flag=1;"
   ```
3. 回后台点「出口识别 → 计费」→ 提示需支付 9 元
4. 到 **停车订单** → 「模拟支付」→ 闸机放行、车位释放
5. 或者打开微信小程序绑定 `沪A12345`，在手机上完成缴费

### 多租户隔离演示（1 分钟）

1. 用 `T002` + `t2admin / 123456` 登录 → 侧边栏/顶部显示「浦东机场停车服务有限公司」，车场只有 LOT002，看不到 T001 的数据
2. 退出，用 `platform / 123456` 登录（租户编码留空）→ 顶部出现「平台运营」标签和租户下拉，侧边栏多出「租户管理」
3. 「租户管理」里能看到 3 个租户各自的车场数/车位数/今日收入，点「进入」即切到该租户上下文
4. 打开大屏时带租户参数：`http://localhost:5173/#/screen?tenantId=2` → 标题、余位、事件全部变成 T002 的数据
5. 「账号管理」也按租户隔离：平台切到 T002 后只看得到 `t2admin`、`gate01` 两个账号；用 T002 管理员去改 T001 的账号 id 会返回 404
6. 命令行验证越权拦截：
   ```bash
   # 用 T002 管理员 token 伪造 X-Tenant-Id: 1，仍然只能看到 LOT002
   curl -s http://127.0.0.1:8080/api/lot/list -H "Authorization: $T2_TOKEN" -H "X-Tenant-Id: 1"
   # 普通租户调租户列表 -> 403
   curl -s http://127.0.0.1:8080/api/tenant/list -H "Authorization: $T2_TOKEN"
   # 跨租户改账号密码 -> 404（t1 的 admin 是 id=2）
   curl -s -X POST "http://127.0.0.1:8080/api/user/2/password?password=666666" -H "Authorization: $T2_TOKEN"
   # 操作员（STAFF）调账号列表 -> 403
   curl -s http://127.0.0.1:8080/api/user/page -H "Authorization: $STAFF_TOKEN"
   ```

### 三条新功能的演示路径

**月卡**：后台「月卡管理」→ 办理月卡（车牌 `沪A11111`，1 个月，¥300）→ 到期日自动算好 → 用该车牌入场、把进场时间改到 5 小时前 → 出场提示「月卡有效，直接放行」且不生成订单。
种子数据已给 `沪B88888` 办了 1 年期月卡，可直接演示。

**无感支付**：后台「无感支付」→ 签约车牌 `沪A12345`（微信支付）→ 该车入场、把进场时间改到 3 小时前 → 出场直接返回「无感支付成功，扣款 ¥9.00，闸机已开」，订单状态已是已支付。解约后再走一遍，则会变成「生成待支付订单」。

**实时余位大屏**：后台左下角「打开余位大屏」→ 新窗口打开 `#/screen?tenantId=当前租户` → 顶部显示「实时推送中」→ 另开一个标签在「设备与道闸」点「入口识别 → 抬杆」，大屏的剩余车位、在场车辆、出入场动态会立刻变化（无需刷新）。

```bash
# 把某车牌的进场时间往前拨 3 小时，便于演示计费/月卡/无感支付
docker exec parking-mysql mysql --default-character-set=utf8mb4 -uroot -proot123456 smart_parking \
  -e "update parking_record set entry_time=date_sub(now(), interval 180 minute) where tenant_id=1 and plate_no='沪A12345' and active_flag=1;"
```

## 九、小程序运行说明

1. 微信开发者工具 → 导入项目 → 选择 `parking-miniapp` 目录（appid 用测试号即可）
2. 详情 → 本地设置 → 勾选 **不校验合法域名**（本地是 http + IP）
3. `app.js` 里 `baseUrl` 默认 `http://127.0.0.1:8080`
   - 真机调试改成电脑局域网 IP，如 `http://192.168.1.100:8080`
4. 多租户：`app.js` 的 `globalData.tenantId`（默认 1 = T001），所有请求自动带 `X-Tenant-Id`；换租户改这个值即可（真实项目里一个小程序通常对应一个租户）
5. 上线前把 `/api/mini/login` 换成真实 `wx.login` + `code2Session` 获取 openid

## 十、后续可以继续做的（二期）

- 储值卡与优惠券、月卡到期自动提醒（短信/小程序订阅消息）
- 车位预约、反向寻车、场内导航
- 报表导出（EasyExcel）、多车场大屏轮播
- 接入真实相机 SDK / MQTT 道闸协议，替换 `parking-device` 里的模拟上报
- 引入 Redis（余位缓存 + 分布式锁）、RabbitMQ（跨服务事件）、XXL-Job（超时停车、月卡到期）

## 十一、环境要求

- JDK 17+（本机 JDK 21 也可，编译目标 17）
- Maven 3.6.3+
- Node.js 18+
- Docker（用于起 MySQL 8）

package com.rhzl.parking.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.device.entity.Device;
import com.rhzl.parking.device.mapper.DeviceMapper;
import com.rhzl.parking.entity.BillingRule;
import com.rhzl.parking.entity.MonthlyCard;
import com.rhzl.parking.entity.ParkArea;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.ParkSpace;
import com.rhzl.parking.entity.SysUser;
import com.rhzl.parking.entity.Tenant;
import com.rhzl.parking.entity.Vehicle;
import com.rhzl.parking.mapper.BillingRuleMapper;
import com.rhzl.parking.mapper.MonthlyCardMapper;
import com.rhzl.parking.mapper.ParkAreaMapper;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkSpaceMapper;
import com.rhzl.parking.mapper.SysUserMapper;
import com.rhzl.parking.mapper.TenantMapper;
import com.rhzl.parking.mapper.VehicleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Supplier;

/**
 * 首次启动初始化演示数据（幂等：已有租户则跳过）
 * <p>
 * 三个租户各一套车场 / 车位 / 计费规则 / 设备，用来直观看到数据隔离。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final TenantMapper tenantMapper;
    private final ParkLotMapper lotMapper;
    private final ParkAreaMapper areaMapper;
    private final ParkSpaceMapper spaceMapper;
    private final BillingRuleMapper billingRuleMapper;
    private final SysUserMapper userMapper;
    private final VehicleMapper vehicleMapper;
    private final MonthlyCardMapper cardMapper;
    private final DeviceMapper deviceMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) {
        Long tenantCount = TenantContext.executeWithout(() -> tenantMapper.selectCount(null));
        if (tenantCount != null && tenantCount > 0) {
            log.info("检测到已有租户数据（{} 个），跳过多租户初始化", tenantCount);
            return;
        }
        log.info("开始初始化多租户演示数据...");

        Tenant t1 = saveTenant("T001", "虹桥枢纽停车运营有限公司", "王经理", "13800000001", "上海虹桥枢纽");
        Tenant t2 = saveTenant("T002", "浦东机场停车服务有限公司", "赵经理", "13800000002", "浦东机场 T2");
        Tenant t3 = saveTenant("T003", "徐家汇商圈停车管理有限公司", "周经理", "13800000003", "徐家汇商圈");

        saveUser(0L, "platform", "平台管理员", SysUser.ROLE_PLATFORM);
        saveUser(t1.getId(), "admin", "王经理", SysUser.ROLE_ADMIN);
        saveUser(t2.getId(), "t2admin", "赵经理", SysUser.ROLE_ADMIN);
        saveUser(t3.getId(), "t3admin", "周经理", SysUser.ROLE_ADMIN);

        // 租户1：虹桥枢纽，60 车位
        initLot(t1, "LOT001", "虹桥枢纽智慧停车场", "上海市闵行区申贵路 1500 号",
                "121.320000", "31.195000", 2, 30, new BigDecimal("5.00"), new BigDecimal("2.00"),
                new BigDecimal("50.00"), "B1/B2 两层各 30 个车位");
        // 租户2：浦东机场，40 车位，计费更贵
        initLot(t2, "LOT002", "浦东机场 T2 停车场", "上海市浦东新区启航路 800 号",
                "121.808000", "31.144000", 1, 40, new BigDecimal("10.00"), new BigDecimal("5.00"),
                new BigDecimal("80.00"), "机场停车，首小时 10 元");
        // 租户3：徐家汇商圈，30 车位
        initLot(t3, "LOT003", "徐家汇商圈停车场", "上海市徐汇区漕溪北路 88 号",
                "121.437000", "31.195000", 1, 30, new BigDecimal("8.00"), new BigDecimal("4.00"),
                new BigDecimal("60.00"), "商圈停车，晚高峰紧张");

        initTenantVehicles(t1, t2, t3);
        initMonthlyCard(t1);

        log.info("多租户演示数据初始化完成：T001/T002/T003，平台账号 platform/123456，租户账号 admin、t2admin、t3admin / 123456");
    }

    private Tenant saveTenant(String code, String name, String contact, String phone, String remark) {
        Tenant tenant = new Tenant();
        tenant.setTenantCode(code);
        tenant.setTenantName(name);
        tenant.setLoginPath(code.toLowerCase());
        tenant.setContact(contact);
        tenant.setPhone(phone);
        tenant.setStatus(1);
        tenant.setExpireDate(LocalDate.now().plusYears(1));
        tenant.setRemark(remark);
        tenant.setCreateTime(LocalDateTime.now());
        tenant.setUpdateTime(LocalDateTime.now());
        tenantMapper.insert(tenant);
        log.info("初始化租户: {} - {}", code, name);
        return tenant;
    }

    private void saveUser(Long tenantId, String username, String realName, String role) {
        SysUser user = new SysUser();
        user.setTenantId(tenantId);
        user.setUsername(username);
        user.setPassword("123456");
        user.setRealName(realName);
        user.setRole(role);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
    }

    /**
     * 在指定租户下建车场 + 区域 + 车位 + 计费规则 + 设备
     */
    private void initLot(Tenant tenant, String lotCode, String lotName, String address,
                         String lng, String lat, int areaCount, int spacesPerArea,
                         BigDecimal basePrice, BigDecimal extraPrice, BigDecimal dailyCap, String remark) {
        inTenant(tenant.getId(), () -> {
            ParkLot lot = new ParkLot();
            lot.setTenantId(tenant.getId());
            lot.setLotCode(lotCode);
            lot.setLotName(lotName);
            lot.setAddress(address);
            lot.setLng(new BigDecimal(lng));
            lot.setLat(new BigDecimal(lat));
            int total = areaCount * spacesPerArea;
            lot.setTotalSpace(total);
            lot.setFreeSpace(total);
            lot.setStatus(1);
            lot.setOpenTime("00:00");
            lot.setCloseTime("24:00");
            lot.setRemark(remark);
            lot.setCreateTime(LocalDateTime.now());
            lot.setUpdateTime(LocalDateTime.now());
            lotMapper.insert(lot);

            String[] prefixes = {"A", "B", "C", "D"};
            for (int i = 0; i < areaCount; i++) {
                ParkArea area = new ParkArea();
                area.setLotId(lot.getId());
                area.setAreaName("P" + (i + 1) + "层-" + prefixes[i] + "区");
                area.setFloorNo(i + 1);
                areaMapper.insert(area);
                for (int n = 1; n <= spacesPerArea; n++) {
                    ParkSpace space = new ParkSpace();
                    space.setLotId(lot.getId());
                    space.setAreaId(area.getId());
                    space.setSpaceNo(prefixes[i] + String.format("%03d", n));
                    space.setSpaceType(1);
                    space.setStatus(0);
                    spaceMapper.insert(space);
                }
            }

            BillingRule rule = new BillingRule();
            rule.setLotId(lot.getId());
            rule.setFreeMinutes(15);
            rule.setBaseMinutes(60);
            rule.setBasePrice(basePrice);
            rule.setExtraUnitMinutes(60);
            rule.setExtraUnitPrice(extraPrice);
            rule.setDailyCap(dailyCap);
            rule.setEnabled(1);
            rule.setCreateTime(LocalDateTime.now());
            billingRuleMapper.insert(rule);

            saveDevice(lot.getId(), lotCode + "-CAM-IN", "入口相机", 1, 1);
            saveDevice(lot.getId(), lotCode + "-GATE-OUT", "出口道闸", 2, 2);

            log.info("  ├─ 车场 {} {} 共 {} 个车位", lotCode, lotName, total);
            return null;
        });
    }

    private void saveDevice(Long lotId, String code, String name, int direction, int dtype) {
        Device device = new Device();
        device.setDeviceCode(code);
        device.setDeviceName(name);
        device.setLotId(lotId);
        device.setDirection(direction);
        device.setDtype(dtype);
        device.setStatus(1);
        device.setLastHeartbeat(LocalDateTime.now());
        deviceMapper.insert(device);
    }

    private void initTenantVehicles(Tenant t1, Tenant t2, Tenant t3) {
        inTenant(t1.getId(), () -> {
            saveVehicle("沪A12345", "蓝色", "张先生", 1);
            saveVehicle("沪B88888", "绿色", "李女士", 2);
            saveVehicle("沪C00000", "白色", "物业公务车", 3);
            return null;
        });
        inTenant(t2.getId(), () -> {
            saveVehicle("沪D66666", "蓝色", "陈先生", 1);
            saveVehicle("沪D88888", "黑色", "刘女士", 2);
            return null;
        });
        inTenant(t3.getId(), () -> {
            saveVehicle("沪E77777", "白色", "孙先生", 1);
            return null;
        });
    }

    /**
     * 演示月卡：租户1 给「沪B88888」办理一年期月卡
     */
    private void initMonthlyCard(Tenant tenant) {
        inTenant(tenant.getId(), () -> {
            ParkLot lot = lotMapper.selectOne(Wrappers.<ParkLot>lambdaQuery()
                    .eq(ParkLot::getLotCode, "LOT001").last("limit 1"));
            if (lot == null) {
                return null;
            }
            MonthlyCard card = new MonthlyCard();
            card.setPlateNo("沪B88888");
            card.setLotId(lot.getId());
            card.setStartDate(LocalDate.now());
            card.setEndDate(LocalDate.now().plusMonths(12).minusDays(1));
            card.setMonths(12);
            card.setAmount(new BigDecimal("3600.00"));
            card.setStatus(1);
            card.setRemark("演示月卡（李女士）");
            card.setCreateTime(LocalDateTime.now());
            cardMapper.insert(card);
            log.info("  ├─ 演示月卡：沪B88888 有效期至 {}", card.getEndDate());
            return null;
        });
    }

    private void saveVehicle(String plateNo, String color, String owner, int type) {
        Vehicle vehicle = new Vehicle();
        vehicle.setPlateNo(plateNo);
        vehicle.setPlateColor(color);
        vehicle.setOwnerName(owner);
        vehicle.setVtype(type);
        vehicle.setStatus(1);
        vehicle.setCreateTime(LocalDateTime.now());
        vehicleMapper.insert(vehicle);
    }

    private void inTenant(Long tenantId, Supplier<?> action) {
        TenantContext.executeAs(tenantId, action);
    }
}

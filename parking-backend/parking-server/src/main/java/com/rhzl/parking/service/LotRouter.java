package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.mapper.ParkLotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 车场 → 租户路由。
 * <p>
 * 设备上报、小程序这类「还没登录、只带车场编码」的入口，靠车场编码反查所属租户，
 * 查到之后把当前线程切到该租户，后面的所有 SQL 才是租户内可见的。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LotRouter {

    private final ParkLotMapper lotMapper;

    /**
     * 按车场编码找车场，并绑定到它所属的租户
     */
    public ParkLot bind(String lotCode) {
        ParkLot lot = find(lotCode);
        if (lot != null && lot.getTenantId() != null) {
            TenantContext.set(lot.getTenantId());
        }
        return lot;
    }

    /**
     * 按车场编码找车场（跨租户查询，不改变上下文）
     */
    public ParkLot find(String lotCode) {
        if (!StringUtils.hasText(lotCode)) {
            return null;
        }
        return TenantContext.executeWithout(() -> lotMapper.selectOne(Wrappers.<ParkLot>lambdaQuery()
                .eq(ParkLot::getLotCode, lotCode.trim()).last("limit 1")));
    }

    /**
     * 当前租户下的第一个营业车场（车主端默认车场）
     */
    public ParkLot current() {
        return lotMapper.selectOne(Wrappers.<ParkLot>lambdaQuery()
                .eq(ParkLot::getStatus, 1)
                .orderByAsc(ParkLot::getId)
                .last("limit 1"));
    }
}

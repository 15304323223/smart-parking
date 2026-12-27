package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.BillingRuleDTO;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.entity.BillingRule;
import com.rhzl.parking.mapper.BillingRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 计费规则与费用计算
 */
@Service
@RequiredArgsConstructor
public class BillingService {

    /** 一个计费周期（24 小时） */
    private static final long PERIOD_MINUTES = 24 * 60L;

    private final BillingRuleMapper billingRuleMapper;

    /**
     * 取车场计费规则，没有则返回系统默认规则（不入库）
     */
    public BillingRule getRule(Long lotId) {
        List<BillingRule> list = billingRuleMapper.selectList(Wrappers.<BillingRule>lambdaQuery()
                .eq(BillingRule::getLotId, lotId)
                .eq(BillingRule::getEnabled, 1)
                .last("limit 1"));
        if (!list.isEmpty()) {
            return list.get(0);
        }
        return defaultRule(lotId);
    }

    public BillingRuleDTO getDto(Long lotId) {
        BillingRule rule = billingRuleMapper.selectOne(Wrappers.<BillingRule>lambdaQuery()
                .eq(BillingRule::getLotId, lotId).last("limit 1"));
        BillingRuleDTO dto = new BillingRuleDTO();
        BeanUtils.copyProperties(rule == null ? defaultRule(lotId) : rule, dto);
        return dto;
    }

    public void save(Long lotId, BillingRuleDTO dto) {
        BillingRule rule = billingRuleMapper.selectOne(Wrappers.<BillingRule>lambdaQuery()
                .eq(BillingRule::getLotId, lotId).last("limit 1"));
        BillingRule entity = new BillingRule();
        BeanUtils.copyProperties(dto, entity);
        entity.setLotId(lotId);
        if (entity.getEnabled() == null) {
            entity.setEnabled(1);
        }
        if (rule == null) {
            entity.setCreateTime(LocalDateTime.now());
            billingRuleMapper.insert(entity);
        } else {
            entity.setId(rule.getId());
            billingRuleMapper.updateById(entity);
        }
    }

    /**
     * 按规则计算费用
     * 1. 停放时长不超过免费时长 → 0 元
     * 2. 超出免费时长后：首 baseMinutes 收 basePrice，之后每 extraUnitMinutes 收 extraUnitPrice（不足一单位按一单位）
     * 3. 每满 24 小时为一个周期，单周期不超过 dailyCap，跨天累加
     */
    public BigDecimal calculate(BillingRule rule, long minutes) {
        if (rule == null || minutes <= 0) {
            return BigDecimal.ZERO;
        }
        int free = rule.getFreeMinutes() == null ? 0 : rule.getFreeMinutes();
        if (minutes <= free) {
            return BigDecimal.ZERO;
        }
        long effective = minutes - free;
        BigDecimal total = BigDecimal.ZERO;
        long remaining = effective;
        while (remaining > 0) {
            long period = Math.min(remaining, PERIOD_MINUTES);
            BigDecimal fee = chargeOnePeriod(rule, period);
            BigDecimal cap = rule.getDailyCap();
            if (cap != null && cap.compareTo(BigDecimal.ZERO) > 0 && fee.compareTo(cap) > 0) {
                fee = cap;
            }
            total = total.add(fee);
            remaining -= period;
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal chargeOnePeriod(BillingRule rule, long minutes) {
        BigDecimal fee = rule.getBasePrice();
        int baseMinutes = rule.getBaseMinutes() == null ? 60 : rule.getBaseMinutes();
        if (minutes > baseMinutes) {
            long extra = minutes - baseMinutes;
            int unit = rule.getExtraUnitMinutes() == null || rule.getExtraUnitMinutes() <= 0
                    ? 60 : rule.getExtraUnitMinutes();
            long units = (extra + unit - 1) / unit;
            fee = fee.add(rule.getExtraUnitPrice().multiply(BigDecimal.valueOf(units)));
        }
        return fee;
    }

    private BillingRule defaultRule(Long lotId) {
        BillingRule rule = new BillingRule();
        rule.setLotId(lotId);
        rule.setFreeMinutes(15);
        rule.setBaseMinutes(60);
        rule.setBasePrice(new BigDecimal("5.00"));
        rule.setExtraUnitMinutes(60);
        rule.setExtraUnitPrice(new BigDecimal("2.00"));
        rule.setDailyCap(new BigDecimal("50.00"));
        rule.setEnabled(1);
        return rule;
    }

    /**
     * 计费规则合法性校验
     */
    public void validate(BillingRuleDTO dto) {
        if (dto.getFreeMinutes() < 0) {
            throw new BizException("免费时长不能为负数");
        }
        if (dto.getBaseMinutes() <= 0 || dto.getExtraUnitMinutes() <= 0) {
            throw new BizException("计费时长必须大于 0");
        }
        if (dto.getBasePrice().compareTo(BigDecimal.ZERO) < 0 || dto.getExtraUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("单价不能为负数");
        }
    }
}

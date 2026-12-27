package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rhzl.parking.api.dto.CardCreateDTO;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.common.util.PlateUtil;
import com.rhzl.parking.entity.MonthlyCard;
import com.rhzl.parking.mapper.MonthlyCardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 月卡：有效期内的车辆出场不收费
 */
@Service
@RequiredArgsConstructor
public class MonthlyCardService {

    /** 默认月卡单价 */
    private static final BigDecimal PRICE_PER_MONTH = new BigDecimal("300.00");

    private final MonthlyCardMapper cardMapper;

    /**
     * 查询该车牌在该车场当前有效的月卡
     */
    public MonthlyCard validCard(String plateNo, Long lotId) {
        String plate = PlateUtil.normalize(plateNo);
        LocalDate today = LocalDate.now();
        List<MonthlyCard> cards = cardMapper.selectList(Wrappers.<MonthlyCard>lambdaQuery()
                .eq(MonthlyCard::getPlateNo, plate)
                .eq(lotId != null, MonthlyCard::getLotId, lotId)
                .eq(MonthlyCard::getStatus, 1)
                .le(MonthlyCard::getStartDate, today)
                .ge(MonthlyCard::getEndDate, today)
                .orderByDesc(MonthlyCard::getEndDate)
                .last("limit 1"));
        return cards.isEmpty() ? null : cards.get(0);
    }

    public boolean isValid(String plateNo, Long lotId) {
        return validCard(plateNo, lotId) != null;
    }

    /**
     * 该车牌最近一张月卡（含已过期，用于展示）
     */
    public MonthlyCard latestByPlate(String plateNo) {
        List<MonthlyCard> cards = cardMapper.selectList(Wrappers.<MonthlyCard>lambdaQuery()
                .eq(MonthlyCard::getPlateNo, PlateUtil.normalize(plateNo))
                .orderByDesc(MonthlyCard::getEndDate)
                .last("limit 1"));
        return cards.isEmpty() ? null : cards.get(0);
    }

    public PageResult<MonthlyCard> page(long pageNum, long pageSize, String plateNo, Integer status) {
        LambdaQueryWrapper<MonthlyCard> wrapper = Wrappers.<MonthlyCard>lambdaQuery();
        if (StringUtils.hasText(plateNo)) {
            wrapper.like(MonthlyCard::getPlateNo, PlateUtil.normalize(plateNo));
        }
        if (status != null) {
            wrapper.eq(MonthlyCard::getStatus, status);
        }
        wrapper.orderByDesc(MonthlyCard::getId);
        IPage<MonthlyCard> page = cardMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    /**
     * 办理 / 续费：已有有效月卡则在到期日基础上顺延，否则从今天起算
     */
    @Transactional(rollbackFor = Exception.class)
    public MonthlyCard create(CardCreateDTO dto) {
        String plate = PlateUtil.normalize(dto.getPlateNo());
        int months = dto.getMonths() == null || dto.getMonths() < 1 ? 1 : dto.getMonths();
        LocalDate today = LocalDate.now();

        MonthlyCard current = validCard(plate, dto.getLotId());
        if (current != null) {
            // 续费：在到期日基础上顺延
            current.setEndDate(current.getEndDate().plusMonths(months));
            current.setMonths(current.getMonths() == null ? months : current.getMonths() + months);
            current.setAmount((current.getAmount() == null ? BigDecimal.ZERO : current.getAmount())
                    .add(calcAmount(dto, months)));
            cardMapper.updateById(current);
            return current;
        }

        MonthlyCard card = new MonthlyCard();
        card.setPlateNo(plate);
        card.setLotId(dto.getLotId());
        card.setStartDate(today);
        card.setEndDate(today.plusMonths(months).minusDays(1));
        card.setMonths(months);
        card.setAmount(calcAmount(dto, months));
        card.setStatus(1);
        card.setRemark(dto.getRemark());
        card.setCreateTime(LocalDateTime.now());
        cardMapper.insert(card);
        return card;
    }

    /**
     * 停用（提前解约 / 退卡）
     */
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long id) {
        MonthlyCard card = cardMapper.selectById(id);
        if (card == null) {
            throw new BizException("月卡不存在");
        }
        card.setStatus(0);
        cardMapper.updateById(card);
    }

    private BigDecimal calcAmount(CardCreateDTO dto, int months) {
        if (dto.getAmount() != null) {
            return dto.getAmount();
        }
        return PRICE_PER_MONTH.multiply(BigDecimal.valueOf(months));
    }
}

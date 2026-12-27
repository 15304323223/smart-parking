package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.common.util.PlateUtil;
import com.rhzl.parking.entity.AutoPayContract;
import com.rhzl.parking.mapper.AutoPayContractMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 无感支付：已签约车辆出场自动扣款并直接开闸
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AutoPayService {

    private final AutoPayContractMapper contractMapper;

    public boolean isSigned(String plateNo) {
        String plate = PlateUtil.normalize(plateNo);
        Long count = contractMapper.selectCount(Wrappers.<AutoPayContract>lambdaQuery()
                .eq(AutoPayContract::getPlateNo, plate)
                .eq(AutoPayContract::getStatus, 1));
        return count != null && count > 0;
    }

    /**
     * 签约（已存在则复用记录并重新置为生效）
     */
    @Transactional(rollbackFor = Exception.class)
    public AutoPayContract sign(String plateNo, String channel) {
        String plate = PlateUtil.normalize(plateNo);
        AutoPayContract contract = contractMapper.selectOne(Wrappers.<AutoPayContract>lambdaQuery()
                .eq(AutoPayContract::getPlateNo, plate).last("limit 1"));
        if (contract == null) {
            contract = new AutoPayContract();
            contract.setPlateNo(plate);
            contract.setChannel(channel == null ? "WECHAT" : channel);
            contract.setStatus(1);
            contract.setSignTime(LocalDateTime.now());
            contract.setCreateTime(LocalDateTime.now());
            contractMapper.insert(contract);
        } else {
            contract.setStatus(1);
            contract.setChannel(channel == null ? contract.getChannel() : channel);
            contract.setSignTime(LocalDateTime.now());
            contract.setCancelTime(null);
            contractMapper.updateById(contract);
        }
        log.info("无感支付签约成功: 车牌={}, 渠道={}", plate, contract.getChannel());
        return contract;
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(String plateNo) {
        String plate = PlateUtil.normalize(plateNo);
        AutoPayContract contract = contractMapper.selectOne(Wrappers.<AutoPayContract>lambdaQuery()
                .eq(AutoPayContract::getPlateNo, plate).last("limit 1"));
        if (contract == null) {
            throw new BizException("该车牌未签约无感支付");
        }
        contract.setStatus(0);
        contract.setCancelTime(LocalDateTime.now());
        contractMapper.updateById(contract);
        log.info("无感支付解约: 车牌={}", plate);
    }

    public PageResult<AutoPayContract> page(long pageNum, long pageSize, String plateNo, Integer status) {
        LambdaQueryWrapper<AutoPayContract> wrapper = Wrappers.<AutoPayContract>lambdaQuery();
        if (StringUtils.hasText(plateNo)) {
            wrapper.like(AutoPayContract::getPlateNo, PlateUtil.normalize(plateNo));
        }
        if (status != null) {
            wrapper.eq(AutoPayContract::getStatus, status);
        }
        wrapper.orderByDesc(AutoPayContract::getId);
        IPage<AutoPayContract> page = contractMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }
}

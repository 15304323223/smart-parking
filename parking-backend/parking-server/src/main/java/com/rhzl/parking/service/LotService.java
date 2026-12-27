package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.entity.ParkArea;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.ParkSpace;
import com.rhzl.parking.mapper.ParkAreaMapper;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkSpaceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 车场管理
 */
@Service
@RequiredArgsConstructor
public class LotService {

    private final ParkLotMapper lotMapper;
    private final ParkAreaMapper areaMapper;
    private final ParkSpaceMapper spaceMapper;

    public List<ParkLot> listAll() {
        return lotMapper.selectList(Wrappers.<ParkLot>lambdaQuery().orderByAsc(ParkLot::getId));
    }

    public PageResult<ParkLot> page(long pageNum, long pageSize, String keyword) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ParkLot> wrapper =
                Wrappers.<ParkLot>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(ParkLot::getLotName, keyword)
                    .or().like(ParkLot::getLotCode, keyword));
        }
        wrapper.orderByDesc(ParkLot::getId);
        IPage<ParkLot> page = lotMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    public ParkLot detail(Long id) {
        ParkLot lot = lotMapper.selectById(id);
        if (lot == null) {
            throw new BizException("车场不存在");
        }
        return lot;
    }

    /**
     * 车场平面图数据：区域 + 车位
     */
    public Map<String, Object> spaceMap(Long lotId) {
        List<ParkArea> areas = areaMapper.selectList(Wrappers.<ParkArea>lambdaQuery()
                .eq(ParkArea::getLotId, lotId).orderByAsc(ParkArea::getId));
        List<ParkSpace> spaces = spaceMapper.selectList(Wrappers.<ParkSpace>lambdaQuery()
                .eq(ParkSpace::getLotId, lotId).orderByAsc(ParkSpace::getSpaceNo));
        Map<String, Object> result = new HashMap<>();
        result.put("lot", lotMapper.selectById(lotId));
        result.put("areas", areas);
        result.put("spaces", spaces);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public ParkLot save(ParkLot lot) {
        if (!StringUtils.hasText(lot.getLotCode())) {
            throw new BizException("车场编码不能为空");
        }
        ParkLot existed = lotMapper.selectOne(Wrappers.<ParkLot>lambdaQuery()
                .eq(ParkLot::getLotCode, lot.getLotCode()).last("limit 1"));
        if (lot.getId() == null) {
            if (existed != null) {
                throw new BizException("车场编码已存在");
            }
            lot.setCreateTime(LocalDateTime.now());
            lot.setUpdateTime(LocalDateTime.now());
            if (lot.getFreeSpace() == null) {
                lot.setFreeSpace(lot.getTotalSpace() == null ? 0 : lot.getTotalSpace());
            }
            if (lot.getStatus() == null) {
                lot.setStatus(1);
            }
            lotMapper.insert(lot);
        } else {
            if (existed != null && !existed.getId().equals(lot.getId())) {
                throw new BizException("车场编码已被占用");
            }
            lot.setUpdateTime(LocalDateTime.now());
            lotMapper.updateById(lot);
        }
        return lot;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        lotMapper.deleteById(id);
        areaMapper.delete(Wrappers.<ParkArea>lambdaQuery().eq(ParkArea::getLotId, id));
        spaceMapper.delete(Wrappers.<ParkSpace>lambdaQuery().eq(ParkSpace::getLotId, id));
    }

    /**
     * 批量生成车位：区域名 + 起始编号 + 数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int generateSpaces(Long lotId, String areaName, String prefix, int count, int spaceType) {
        ParkLot lot = detail(lotId);
        ParkArea area = areaMapper.selectOne(Wrappers.<ParkArea>lambdaQuery()
                .eq(ParkArea::getLotId, lotId).eq(ParkArea::getAreaName, areaName).last("limit 1"));
        if (area == null) {
            area = new ParkArea();
            area.setLotId(lotId);
            area.setAreaName(areaName);
            area.setFloorNo(1);
            areaMapper.insert(area);
        }
        int created = 0;
        for (int i = 1; i <= count; i++) {
            String spaceNo = prefix + String.format("%03d", i);
            Long exists = spaceMapper.selectCount(Wrappers.<ParkSpace>lambdaQuery()
                    .eq(ParkSpace::getLotId, lotId).eq(ParkSpace::getSpaceNo, spaceNo));
            if (exists != null && exists > 0) {
                continue;
            }
            ParkSpace space = new ParkSpace();
            space.setLotId(lotId);
            space.setAreaId(area.getId());
            space.setSpaceNo(spaceNo);
            space.setSpaceType(spaceType);
            space.setStatus(0);
            spaceMapper.insert(space);
            created++;
        }
        Long total = spaceMapper.selectCount(Wrappers.<ParkSpace>lambdaQuery()
                .eq(ParkSpace::getLotId, lotId));
        Long free = spaceMapper.selectCount(Wrappers.<ParkSpace>lambdaQuery()
                .eq(ParkSpace::getLotId, lotId).eq(ParkSpace::getStatus, 0));
        lot.setTotalSpace(total.intValue());
        lot.setFreeSpace(free.intValue());
        lot.setUpdateTime(LocalDateTime.now());
        lotMapper.updateById(lot);
        return created;
    }
}

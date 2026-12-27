package com.rhzl.parking.controller;

import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.service.LotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "02-车场管理")
@RestController
@RequestMapping("/api/lot")
@RequiredArgsConstructor
public class LotController {

    private final LotService lotService;

    @Operation(summary = "全部车场（下拉用）")
    @GetMapping("/list")
    public R<List<ParkLot>> list() {
        return R.ok(lotService.listAll());
    }

    @Operation(summary = "车场分页")
    @GetMapping("/page")
    public R<PageResult<ParkLot>> page(@RequestParam(defaultValue = "1") long pageNum,
                                       @RequestParam(defaultValue = "10") long pageSize,
                                       @RequestParam(required = false) String keyword) {
        return R.ok(lotService.page(pageNum, pageSize, keyword));
    }

    @Operation(summary = "车场详情")
    @GetMapping("/{id}")
    public R<ParkLot> detail(@PathVariable Long id) {
        return R.ok(lotService.detail(id));
    }

    @Operation(summary = "新增车场")
    @PostMapping
    public R<ParkLot> create(@RequestBody ParkLot lot) {
        lot.setId(null);
        return R.ok(lotService.save(lot));
    }

    @Operation(summary = "修改车场")
    @PutMapping
    public R<ParkLot> update(@RequestBody ParkLot lot) {
        return R.ok(lotService.save(lot));
    }

    @Operation(summary = "删除车场")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        lotService.delete(id);
        return R.ok();
    }

    @Operation(summary = "车场平面图（区域+车位）")
    @GetMapping("/{id}/space-map")
    public R<Map<String, Object>> spaceMap(@PathVariable Long id) {
        return R.ok(lotService.spaceMap(id));
    }

    @Operation(summary = "批量生成车位")
    @PostMapping("/{id}/spaces/generate")
    public R<Integer> generate(@PathVariable Long id,
                               @RequestParam String areaName,
                               @RequestParam String prefix,
                               @RequestParam int count,
                               @RequestParam(defaultValue = "1") int spaceType) {
        return R.ok(lotService.generateSpaces(id, areaName, prefix, count, spaceType));
    }
}

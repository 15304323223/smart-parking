package com.rhzl.parking.controller;

import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.service.RecordService;
import com.rhzl.parking.vo.RecordVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "03-停车记录")
@RestController
@RequestMapping("/api/record")
@RequiredArgsConstructor
public class RecordController {

    private final RecordService recordService;

    @Operation(summary = "在场车辆")
    @GetMapping("/on-site")
    public R<PageResult<RecordVO>> onSite(@RequestParam(defaultValue = "1") long pageNum,
                                         @RequestParam(defaultValue = "10") long pageSize,
                                         @RequestParam(required = false) Long lotId,
                                         @RequestParam(required = false) String keyword) {
        return R.ok(recordService.onSite(pageNum, pageSize, lotId, keyword));
    }

    @Operation(summary = "历史记录")
    @GetMapping("/history")
    public R<PageResult<RecordVO>> history(@RequestParam(defaultValue = "1") long pageNum,
                                          @RequestParam(defaultValue = "10") long pageSize,
                                          @RequestParam(required = false) Long lotId,
                                          @RequestParam(required = false) String keyword) {
        return R.ok(recordService.history(pageNum, pageSize, lotId, keyword));
    }
}

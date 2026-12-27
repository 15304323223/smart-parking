package com.rhzl.parking.controller;

import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.entity.AutoPayContract;
import com.rhzl.parking.service.AutoPayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "11-无感支付")
@RestController
@RequestMapping("/api/autopay")
@RequiredArgsConstructor
public class AutoPayController {

    private final AutoPayService autoPayService;

    @Operation(summary = "签约列表")
    @GetMapping("/page")
    public R<PageResult<AutoPayContract>> page(@RequestParam(defaultValue = "1") long pageNum,
                                               @RequestParam(defaultValue = "10") long pageSize,
                                               @RequestParam(required = false) String plateNo,
                                               @RequestParam(required = false) Integer status) {
        return R.ok(autoPayService.page(pageNum, pageSize, plateNo, status));
    }

    @Operation(summary = "签约无感支付")
    @PostMapping("/sign")
    public R<AutoPayContract> sign(@RequestParam String plateNo,
                                   @RequestParam(defaultValue = "WECHAT") String channel) {
        return R.ok(autoPayService.sign(plateNo, channel));
    }

    @Operation(summary = "解约无感支付")
    @PostMapping("/{plateNo}/cancel")
    public R<Void> cancel(@PathVariable String plateNo) {
        autoPayService.cancel(plateNo);
        return R.ok();
    }
}

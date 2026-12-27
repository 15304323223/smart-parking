package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.PayResult;
import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.entity.ParkingOrder;
import com.rhzl.parking.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "04-订单与支付")
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "订单分页")
    @GetMapping("/page")
    public R<PageResult<ParkingOrder>> page(@RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize,
                                           @RequestParam(required = false) String plateNo,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(required = false) Long lotId) {
        return R.ok(orderService.page(pageNum, pageSize, plateNo, status, lotId));
    }

    @Operation(summary = "模拟支付")
    @PostMapping("/{orderNo}/pay")
    public R<PayResult> pay(@PathVariable String orderNo,
                            @RequestParam(defaultValue = "MOCK") String payType) {
        return R.ok(orderService.pay(orderNo, payType));
    }

    @Operation(summary = "后台免单放行")
    @PostMapping("/{orderNo}/free-pass")
    public R<PayResult> freePass(@PathVariable String orderNo) {
        return R.ok(orderService.adminFreePass(orderNo));
    }
}

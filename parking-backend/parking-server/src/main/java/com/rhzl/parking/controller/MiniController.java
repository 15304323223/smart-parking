package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.MiniRecordDTO;
import com.rhzl.parking.api.dto.PayResult;
import com.rhzl.parking.api.dto.PlateLoginRequest;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.entity.AutoPayContract;
import com.rhzl.parking.entity.MonthlyCard;
import com.rhzl.parking.entity.ParkingOrder;
import com.rhzl.parking.service.MiniService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Tag(name = "08-车主端小程序")
@RestController
@RequestMapping("/api/mini")
@RequiredArgsConstructor
public class MiniController {

    private final MiniService miniService;

    @Operation(summary = "车牌登录")
    @PostMapping("/login")
    public R<Map<String, Object>> login(@Valid @RequestBody PlateLoginRequest request) {
        String token = miniService.login(request.getPlateNo());
        return R.ok(Map.of("token", token, "plateNo", request.getPlateNo()));
    }

    @Operation(summary = "我的车辆状态与预估费用")
    @GetMapping("/info")
    public R<MiniRecordDTO> info(@RequestParam String plateNo) {
        return R.ok(miniService.myInfo(plateNo));
    }

    @Operation(summary = "我的停车记录")
    @GetMapping("/orders")
    public R<List<ParkingOrder>> orders(@RequestParam String plateNo) {
        return R.ok(miniService.myOrders(plateNo));
    }

    @Operation(summary = "预估费用")
    @GetMapping("/estimate")
    public R<BigDecimal> estimate(@RequestParam String plateNo) {
        return R.ok(miniService.estimate(plateNo));
    }

    @Operation(summary = "我的月卡（最近一张，含过期）")
    @GetMapping("/card")
    public R<MonthlyCard> card(@RequestParam String plateNo) {
        return R.ok(miniService.myCard(plateNo));
    }

    @Operation(summary = "在线办理 / 续费月卡（模拟支付成功）")
    @PostMapping("/card/buy")
    public R<MonthlyCard> buyCard(@RequestParam String plateNo,
                                  @RequestParam(defaultValue = "1") int months) {
        return R.ok(miniService.buyCard(plateNo, months));
    }

    @Operation(summary = "开通无感支付")
    @PostMapping("/autopay/sign")
    public R<AutoPayContract> signAutoPay(@RequestParam String plateNo) {
        return R.ok(miniService.signAutoPay(plateNo));
    }

    @Operation(summary = "关闭无感支付")
    @PostMapping("/autopay/cancel")
    public R<Void> cancelAutoPay(@RequestParam String plateNo) {
        miniService.cancelAutoPay(plateNo);
        return R.ok();
    }

    @Operation(summary = "小程序支付")
    @PostMapping("/pay")
    public R<PayResult> pay(@RequestParam String orderNo) {
        return R.ok(miniService.pay(orderNo));
    }
}

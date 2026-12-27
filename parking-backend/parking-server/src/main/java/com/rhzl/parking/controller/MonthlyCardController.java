package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.CardCreateDTO;
import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.entity.MonthlyCard;
import com.rhzl.parking.service.MonthlyCardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "10-月卡管理")
@RestController
@RequestMapping("/api/card")
@RequiredArgsConstructor
public class MonthlyCardController {

    private final MonthlyCardService cardService;

    @Operation(summary = "月卡分页")
    @GetMapping("/page")
    public R<PageResult<MonthlyCard>> page(@RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize,
                                           @RequestParam(required = false) String plateNo,
                                           @RequestParam(required = false) Integer status) {
        return R.ok(cardService.page(pageNum, pageSize, plateNo, status));
    }

    @Operation(summary = "办理 / 续费月卡（有效期内自动顺延）")
    @PostMapping
    public R<MonthlyCard> create(@Valid @RequestBody CardCreateDTO dto) {
        return R.ok(cardService.create(dto));
    }

    @Operation(summary = "停用月卡")
    @PostMapping("/{id}/disable")
    public R<Void> disable(@PathVariable Long id) {
        cardService.disable(id);
        return R.ok();
    }

    @Operation(summary = "校验月卡是否有效")
    @GetMapping("/check")
    public R<Map<String, Object>> check(@RequestParam String plateNo,
                                        @RequestParam(required = false) Long lotId) {
        MonthlyCard card = cardService.validCard(plateNo, lotId);
        Map<String, Object> result = new HashMap<>();
        result.put("valid", card != null);
        result.put("card", card);
        return R.ok(result);
    }
}

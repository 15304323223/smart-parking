package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.BillingRuleDTO;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "05-计费规则")
@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;

    @Operation(summary = "查询车场计费规则")
    @GetMapping("/{lotId}")
    public R<BillingRuleDTO> get(@PathVariable Long lotId) {
        return R.ok(billingService.getDto(lotId));
    }

    @Operation(summary = "保存车场计费规则")
    @PutMapping("/{lotId}")
    public R<Void> save(@PathVariable Long lotId, @Valid @RequestBody BillingRuleDTO dto) {
        billingService.validate(dto);
        billingService.save(lotId, dto);
        return R.ok();
    }
}

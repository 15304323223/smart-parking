package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.LoginRequest;
import com.rhzl.parking.api.dto.LoginResult;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "01-登录认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "运营后台登录")
    @PostMapping("/login")
    public R<LoginResult> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/info")
    public R<Map<String, Object>> info(@RequestHeader("Authorization") String token) {
        return R.ok(Map.of("token", token));
    }
}

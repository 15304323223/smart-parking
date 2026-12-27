package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.LoginRequest;
import com.rhzl.parking.api.dto.LoginResult;
import com.rhzl.parking.api.dto.PasswordRequest;
import com.rhzl.parking.api.dto.ProfileRequest;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    @Operation(summary = "我的账号信息（账号设置页）")
    @GetMapping("/profile")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.profile());
    }

    @Operation(summary = "修改我的姓名")
    @PutMapping("/profile")
    public R<Map<String, Object>> updateProfile(@Valid @RequestBody ProfileRequest request) {
        return R.ok(authService.updateProfile(request.getRealName()));
    }

    @Operation(summary = "修改我的密码（需校验旧密码）")
    @PostMapping("/password")
    public R<Void> changePassword(@Valid @RequestBody PasswordRequest request) {
        authService.changePassword(request.getOldPassword(), request.getNewPassword());
        return R.ok(null);
    }
}

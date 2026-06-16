package com.it.job_ai_platform.user.controller;

import com.it.job_ai_platform.common.model.LoginRequest;
import com.it.job_ai_platform.common.model.LoginResponse;
import com.it.job_ai_platform.common.model.Result;
import com.it.job_ai_platform.user.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return Result.ok(response);
    }

    @PostMapping("/refresh")
    public Result<LoginResponse> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        LoginResponse response = authService.refresh(refreshToken);
        return Result.ok(response);
    }
}

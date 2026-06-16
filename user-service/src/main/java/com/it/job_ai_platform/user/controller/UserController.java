package com.it.job_ai_platform.user.controller;

import com.it.job_ai_platform.common.model.Result;
import com.it.job_ai_platform.common.model.UserVO;
import com.it.job_ai_platform.common.util.UserContext;
import com.it.job_ai_platform.user.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    @GetMapping("/me")
    public Result<UserVO> me() {
        Long userId = UserContext.getUserId();
        UserVO user = authService.getCurrentUser(userId);
        return Result.ok(user);
    }
}

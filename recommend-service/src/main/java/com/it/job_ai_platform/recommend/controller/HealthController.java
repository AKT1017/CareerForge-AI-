package com.it.job_ai_platform.recommend.controller;

import com.it.job_ai_platform.common.model.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @GetMapping("/actuator/ping")
    public Result<String> ping() {
        return Result.ok("recommend-service is running");
    }
}

package com.it.job_ai_platform.knowledge.controller;

import com.it.job_ai_platform.common.model.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @GetMapping("/actuator/ping")
    public Result<String> ping() {
        return Result.ok("knowledge-service is running");
    }
}

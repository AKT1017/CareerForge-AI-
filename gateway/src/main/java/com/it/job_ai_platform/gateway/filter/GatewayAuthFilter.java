package com.it.job_ai_platform.gateway.filter;

import com.it.job_ai_platform.common.constant.AuthConstants;
import com.it.job_ai_platform.common.util.JwtUtils;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * 网关全局 JWT 鉴权过滤器
 *
 * <p>白名单路径直接放行；其余路径需要有效的 JWT Access Token，
 * 验签通过后将用户 ID 和角色注入请求头，转发给下游微服务。</p>
 */
@Slf4j
@Component
public class GatewayAuthFilter implements GlobalFilter, Ordered {

    private final PathMatcher pathMatcher = new AntPathMatcher();

    @Value("${jwt.secret:careerforge-dev-secret-key-2024-must-be-at-least-256-bits-long}")
    private String jwtSecret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 白名单放行
        if (isWhiteListed(path)) {
            return chain.filter(exchange);
        }

        // OPTIONS 预检请求放行
        if (request.getMethod() != null && "OPTIONS".equalsIgnoreCase(request.getMethod().name())) {
            return chain.filter(exchange);
        }

        // 提取并校验 JWT
        String token = extractToken(request);
        if (token == null) {
            return unauthorized(exchange.getResponse(), "Missing token");
        }

        Claims claims = JwtUtils.parseToken(jwtSecret, token);
        if (claims == null) {
            return unauthorized(exchange.getResponse(), "Invalid or expired token");
        }

        // Refresh Token 不允许走业务路由
        if (JwtUtils.isRefreshToken(claims)) {
            return unauthorized(exchange.getResponse(), "Refresh token not allowed");
        }

        // 将用户信息注入请求头 → 下游微服务读取
        Long userId = JwtUtils.getUserId(claims);
        String role = JwtUtils.getRole(claims);

        ServerHttpRequest mutated = request.mutate()
                .header(AuthConstants.USER_ID_HEADER, String.valueOf(userId))
                .header(AuthConstants.USER_ROLE_HEADER, role)
                .build();

        log.debug("Gateway auth: userId={}, role={}, path={}", userId, role, path);
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    @Override
    public int getOrder() {
        return -100; // 高优先级
    }

    private boolean isWhiteListed(String path) {
        for (String pattern : AuthConstants.WHITE_LIST) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    private String extractToken(ServerHttpRequest request) {
        String authHeader = request.getHeaders().getFirst(AuthConstants.TOKEN_HEADER);
        if (authHeader != null && authHeader.startsWith(AuthConstants.TOKEN_PREFIX)) {
            return authHeader.substring(AuthConstants.TOKEN_PREFIX.length()).trim();
        }
        return null;
    }

    private Mono<Void> unauthorized(ServerHttpResponse response, String message) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":401,\"message\":\"" + message + "\",\"timestamp\":" + System.currentTimeMillis() + "}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }
}

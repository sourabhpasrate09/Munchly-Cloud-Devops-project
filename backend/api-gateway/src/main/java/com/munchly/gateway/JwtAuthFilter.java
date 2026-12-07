package com.munchly.gateway;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Validates the JWT once, at the edge. Downstream services never see the token:
 * they trust the X-User-Id header that this filter sets (and always strips from incoming requests).
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final String USER_HEADER = "X-User-Id";
    private final SecretKey key;

    public JwtAuthFilter(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        boolean isPublic = request.getMethod() == HttpMethod.OPTIONS
                || path.startsWith("/api/auth/")
                || (request.getMethod() == HttpMethod.GET && path.startsWith("/api/restaurants"));

        String userId = null;
        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            userId = subjectOf(header.substring(7));
        }

        if (!isPublic && userId == null) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        final String uid = userId;
        ServerHttpRequest mutated = request.mutate().headers(h -> {
            h.remove(USER_HEADER);
            if (uid != null) {
                h.add(USER_HEADER, uid);
            }
        }).build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private String subjectOf(String token) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public int getOrder() {
        return -1;
    }
}

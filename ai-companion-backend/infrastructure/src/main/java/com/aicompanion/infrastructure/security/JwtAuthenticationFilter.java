package com.aicompanion.infrastructure.security;

import com.aicompanion.infrastructure.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * JWT认证过滤器
 * 仅支持Authorization: Bearer Token方式认证
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        // 从请求中提取Token
        String token = extractToken(request);

        if (token != null && jwtUtil.validateToken(token)) {
            try {
                // 从Token中获取用户信息
                Long userId = jwtUtil.getUserIdFromToken(token);
                String userType = jwtUtil.getUserTypeFromToken(token);
                String tokenType = jwtUtil.getTokenType(token);

                // 只接受Access Token
                if ("access".equals(tokenType)) {
                    // 创建认证信息
                    List<SimpleGrantedAuthority> authorities =
                            Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + userType));

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(userId, null, authorities);

                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 设置到Security上下文
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    log.debug("Set authentication for user: {}, type: {}", userId, userType);

                    // 使用wrapper将userId注入到X-User-Id header，供Controller通过@RequestHeader获取
                    HttpServletRequest wrappedRequest = new UserIdHeaderWrapper(request, userId);
                    filterChain.doFilter(wrappedRequest, response);
                    return;
                }
            } catch (Exception e) {
                log.warn("Failed to set authentication: {}", e.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * HttpServletRequestWrapper，将userId注入到X-User-Id header
     */
    private static class UserIdHeaderWrapper extends HttpServletRequestWrapper {
        private final Long userId;

        UserIdHeaderWrapper(HttpServletRequest request, Long userId) {
            super(request);
            this.userId = userId;
        }

        @Override
        public String getHeader(String name) {
            if ("X-User-Id".equalsIgnoreCase(name)) {
                return String.valueOf(userId);
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if ("X-User-Id".equalsIgnoreCase(name)) {
                return Collections.enumeration(Collections.singletonList(String.valueOf(userId)));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = Collections.list(super.getHeaderNames());
            if (!names.contains("X-User-Id") && !names.contains("x-user-id")) {
                names = new java.util.ArrayList<>(names);
                names.add("X-User-Id");
            }
            return Collections.enumeration(names);
        }
    }

    /**
     * 从请求Header中提取Token
     *
     * @param request HTTP请求
     * @return JWT Token，如果不存在返回null
     */
    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (bearerToken != null && bearerToken.startsWith(BEARER_PREFIX)) {
            String token = bearerToken.substring(BEARER_PREFIX.length());
            log.debug("Extracted token from Authorization header");
            return token;
        }

        return null;
    }

    /**
     * 判断是否应该跳过此过滤器
     * 对于某些路径（如登录、注册），不需要JWT认证
     *
     * @param request HTTP请求
     * @return 是否跳过
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/auth") ||
               path.startsWith("/swagger-ui") ||
               path.startsWith("/v3/api-docs") ||
               path.startsWith("/actuator");
    }
}

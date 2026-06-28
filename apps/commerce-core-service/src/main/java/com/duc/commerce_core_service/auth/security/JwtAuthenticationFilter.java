package com.duc.commerce_core_service.auth.security;

import com.duc.commerce_core_service.auth.enums.TokenType;
import com.duc.commerce_core_service.auth.service.JwtService;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            RestAuthenticationEntryPoint authenticationEntryPoint
    ) {
        this.jwtService = jwtService;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String token = header.substring(7);

            Claims claims = jwtService.parseClaims(token);

            if (jwtService.tokenType(claims) != TokenType.ACCESS) {
                SecurityContextHolder.clearContext();

                authenticationEntryPoint.handle(
                        request,
                        response,
                        ErrorCode.UNAUTHORIZED,
                        "Access token required"
                );
                return;
            }

            AuthenticatedUser user = jwtService.toAuthenticatedUser(claims); 
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            user,
                            null,
                            user.grantedAuthorities()
                    );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (UnauthorizedException ex) {
            SecurityContextHolder.clearContext();

            authenticationEntryPoint.handle(
                    request,
                    response,
                    ex.getErrorCode(),
                    ex.getMessage()
            );
        } catch (IllegalArgumentException | NullPointerException ex) {
            SecurityContextHolder.clearContext();

            authenticationEntryPoint.handle(
                    request,
                    response,
                    ErrorCode.UNAUTHORIZED,
                    "Invalid or expired token"
            );
        }
    }
}
package com.ninjarpg.service;

import com.ninjarpg.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthContext {
    public Long currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long id)) {
            throw new ApiException("NAO_AUTENTICADO", "Faça login para continuar", HttpStatus.UNAUTHORIZED);
        }
        return id;
    }
}

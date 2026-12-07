package com.ninjarpg.exception;

import org.springframework.http.HttpStatus;

/** Erro de domínio: vira {code, message} na API. */
public class ApiException extends RuntimeException {
    private final String code;
    private final HttpStatus status;
    public ApiException(String code, String message, HttpStatus status) {
        super(message); this.code = code; this.status = status;
    }
    public ApiException(String code, String message) { this(code, message, HttpStatus.BAD_REQUEST); }
    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
}

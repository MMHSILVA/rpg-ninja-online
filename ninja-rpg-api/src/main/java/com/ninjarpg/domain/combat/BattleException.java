package com.ninjarpg.domain.combat;

/** Erro de domínio do motor de combate. O `code` vira o `code` do erro da API. */
public class BattleException extends RuntimeException {
    private final String code;
    public BattleException(String code, String message) { super(message); this.code = code; }
    public String getCode() { return code; }
}

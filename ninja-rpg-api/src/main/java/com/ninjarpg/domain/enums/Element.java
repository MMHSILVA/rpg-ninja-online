package com.ninjarpg.domain.enums;

/** Elementos do universo original de Kairen. Ciclo de vantagem: FOGO>Vento>TERRA>RAIO>AGUA>FOGO. SOMBRA é neutro. */
public enum Element {
    FOGO, AGUA, RAIO, TERRA, VENTO, SOMBRA;

    /** Multiplicador de afinidade: 1.5 vantagem, 0.75 desvantagem, 1.0 neutro. */
    public static double affinity(Element attacker, Element defender) {
        if (attacker == SOMBRA || defender == SOMBRA) return 1.0;
        if (attacker == defender) return 1.0;
        return switch (attacker) {
            case FOGO -> defender == VENTO ? 1.5 : 0.75;   // fogo forte vs vento, fraco vs água
            case AGUA -> defender == FOGO ? 1.5 : 0.75;   // água forte vs fogo, fraco vs raio
            case RAIO -> defender == AGUA ? 1.5 : 0.75;   // raio forte vs água, fraco vs terra
            case TERRA -> defender == RAIO ? 1.5 : 0.75;  // terra forte vs raio, fraco vs vento
            case VENTO -> defender == TERRA ? 1.5 : 0.75; // vento forte vs terra, fraco vs fogo
            default -> 1.0;
        };
    }
}

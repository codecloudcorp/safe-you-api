package br.com.safeyou.backend.enums;

public enum NivelEmbaixador {
    INICIANTE(0.20),
    GOLD(0.25),
    PREMIUM(0.30);

    private final double comissao;
    NivelEmbaixador(double comissao) { this.comissao = comissao; }
    public double getComissao() { return comissao; }
}
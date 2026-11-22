package com.farol.farol_backend.service;

/** Calcula conclusão apenas a partir dos requisitos obrigatórios persistidos. */
public final class ProgressoIlha {
    private ProgressoIlha() {}
    public record Resultado(int percentual, boolean concluida) {}
    public static Resultado calcular(long obrigatorios, long concluidos) {
        if (obrigatorios < 0 || concluidos < 0 || concluidos > obrigatorios) throw new IllegalArgumentException("Contagem de requisitos inválida.");
        int percentual=obrigatorios==0?100:(int)Math.round(concluidos*100.0/obrigatorios);
        return new Resultado(percentual,percentual==100);
    }
}

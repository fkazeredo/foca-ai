package com.fksoftwares.focaai.domain;

public record Saida(long limite, long reserva, long gastos) {
    public Saida {
        if (limite < reserva || reserva < 0 || gastos < 0) throw new IllegalArgumentException("Revise o limite e a reserva");
    }
    public long livre() { return limite - reserva - gastos; }
    public Saida gastar(long valor) {
        if (valor <= 0) throw new IllegalArgumentException("Informe um valor positivo");
        return new Saida(limite,reserva,Math.addExact(gastos,valor));
    }
}

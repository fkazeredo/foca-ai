package com.fksoftwares.focaai.domain;

public final class Saida {
  private final long limite;
  private final long reserva;
  private final long gastos;

  public Saida(long limite, long reserva, long gastos) {
    if (limite < reserva || reserva < 0 || gastos < 0)
      throw new IllegalArgumentException("Revise o limite e a reserva");
    this.limite = limite;
    this.reserva = reserva;
    this.gastos = gastos;
  }

  public long limite() {
    return limite;
  }

  public long reserva() {
    return reserva;
  }

  public long gastos() {
    return gastos;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Saida that
        && java.util.Objects.equals(limite, that.limite)
        && java.util.Objects.equals(reserva, that.reserva)
        && java.util.Objects.equals(gastos, that.gastos);
  }

  @Override
  public int hashCode() {
    return java.util.Objects.hash(limite, reserva, gastos);
  }

  public long livre() {
    return limite - reserva - gastos;
  }

  public Saida gastar(long valor) {
    if (valor <= 0) throw new IllegalArgumentException("Informe um valor positivo");
    return new Saida(limite, reserva, Math.addExact(gastos, valor));
  }
}

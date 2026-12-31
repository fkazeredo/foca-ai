package com.fksoftwares.focaai.domain.shared;

public final class Dinheiro {
  public static final Dinheiro ZERO = new Dinheiro(0);
  private final long centavos;

  private Dinheiro(long centavos) {
    this.centavos = centavos;
  }

  public static Dinheiro centavos(long centavos) {
    return new Dinheiro(centavos);
  }

  public static Dinheiro reais(long reais) {
    return new Dinheiro(Math.multiplyExact(reais, 100));
  }

  public long emCentavos() {
    return centavos;
  }

  public Dinheiro somar(Dinheiro outro) {
    return new Dinheiro(Math.addExact(centavos, outro.centavos));
  }

  public Dinheiro subtrair(Dinheiro outro) {
    return new Dinheiro(Math.subtractExact(centavos, outro.centavos));
  }

  public boolean negativo() {
    return centavos < 0;
  }

  public boolean positivo() {
    return centavos > 0;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Dinheiro && ((Dinheiro) outro).centavos == centavos;
  }

  @Override
  public int hashCode() {
    return Long.hashCode(centavos);
  }

  @Override
  public String toString() {
    return "Dinheiro[" + centavos + "]";
  }
}

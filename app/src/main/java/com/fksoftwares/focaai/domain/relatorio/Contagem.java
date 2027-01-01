package com.fksoftwares.focaai.domain.relatorio;

import java.util.Collection;

/** Quantos foram feitos do que estava planejado. */
public final class Contagem {
  private final int feitos;
  private final int planejados;

  public Contagem(int feitos, int planejados) {
    this.feitos = feitos;
    this.planejados = planejados;
  }

  static Contagem de(Collection<Vivido> itens) {
    return new Contagem((int) itens.stream().filter(Vivido::feito).count(), itens.size());
  }

  public int feitos() {
    return feitos;
  }

  public int planejados() {
    return planejados;
  }

  /** Ausência de dados nunca vira zero. */
  public boolean semDados() {
    return planejados == 0;
  }

  public int porcento() {
    return semDados() ? 0 : Math.round(100f * feitos / planejados);
  }
}

package com.fksoftwares.focaai.domain.foco;

/** Leitura dos dois relógios do aparelho: o civil, que pode ser alterado, e o monotônico. */
public final class Instante {
  private final long epoch;
  private final long monotonico;

  public Instante(long epoch, long monotonico) {
    this.epoch = epoch;
    this.monotonico = monotonico;
  }

  public long epoch() {
    return epoch;
  }

  public long monotonico() {
    return monotonico;
  }
}

package com.fksoftwares.focaai.domain.saida;

import java.time.LocalDateTime;

public final class Lembrete {
  public enum Motivo {
    CONFERIR_PLANO,
    ORGANIZAR_VOLTA,
    HORA_DE_VOLTAR
  }

  private final Motivo motivo;
  private final LocalDateTime quando;

  Lembrete(Motivo motivo, LocalDateTime quando) {
    this.motivo = motivo;
    this.quando = quando;
  }

  public Motivo motivo() {
    return motivo;
  }

  public LocalDateTime quando() {
    return quando;
  }
}

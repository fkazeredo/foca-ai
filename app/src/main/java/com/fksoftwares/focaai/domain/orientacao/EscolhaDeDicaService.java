package com.fksoftwares.focaai.domain.orientacao;

import java.time.LocalDateTime;

/** Escolhe a dica pelo período do dia e muda a cada dia, sem sortear. */
public final class EscolhaDeDicaService {
  public Dica escolher(LocalDateTime agora) {
    var dicas = BibliotecaDeDicas.sobre(situacaoDoPeriodo(agora.getHour()));
    return dicas.get((int) (agora.toLocalDate().toEpochDay() % dicas.size()));
  }

  private Situacao situacaoDoPeriodo(int hora) {
    if (hora < 12) return Situacao.PRIORIDADES;
    if (hora < 18) return Situacao.RETOMADA;
    return Situacao.NOITE;
  }
}

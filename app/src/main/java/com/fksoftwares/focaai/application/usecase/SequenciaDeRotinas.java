package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;

/** Libera as rotinas que esperavam outra atividade terminar. Colaborador interno dos casos de uso. */
public final class SequenciaDeRotinas {
  private final RotinaRepositoryPort rotinas;

  public SequenciaDeRotinas(RotinaRepositoryPort rotinas) {
    this.rotinas = rotinas;
  }

  void liberar(Id atividade, LocalDateTime conclusao) {
    for (var rotina : rotinas.todas())
      if (rotina.liberarApos(atividade, conclusao)) rotinas.salvar(rotina);
  }
}

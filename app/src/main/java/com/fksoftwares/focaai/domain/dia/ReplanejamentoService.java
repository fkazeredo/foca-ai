package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalLong;
import java.util.stream.Collectors;

/** Mostra o que ainda cabe hoje. Só olha para o que é flexível e não move nada sozinho. */
public final class ReplanejamentoService {
  public List<SugestaoDeEncaixe> avaliar(
      List<Tarefa> tarefas, OptionalLong minutosLivres, LocalDate hoje) {
    return tarefas.stream()
        .filter(tarefa -> flexivelAte(tarefa, hoje))
        .sorted(
            Comparator.comparing((Tarefa tarefa) -> tarefa.plano().dia().orElse(hoje))
                .thenComparing(tarefa -> tarefa.plano().prioridade()))
        .map(tarefa -> new SugestaoDeEncaixe(tarefa, encaixe(tarefa, minutosLivres)))
        .collect(Collectors.toList());
  }

  private boolean flexivelAte(Tarefa tarefa, LocalDate hoje) {
    var plano = tarefa.plano();
    return tarefa.aberta()
        && plano.hora().isEmpty()
        && plano.dia().filter(dia -> !dia.isAfter(hoje)).isPresent();
  }

  private Encaixe encaixe(Tarefa tarefa, OptionalLong minutosLivres) {
    int minutos = tarefa.plano().minutosEstimados();
    if (minutos == 0) return Encaixe.SEM_ESTIMATIVA;
    return minutosLivres.isEmpty() || minutos <= minutosLivres.getAsLong()
        ? Encaixe.CABE_AGORA
        : Encaixe.NAO_CABE_AGORA;
  }
}

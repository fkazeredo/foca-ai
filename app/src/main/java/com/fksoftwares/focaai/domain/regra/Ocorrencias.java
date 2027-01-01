package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.regra.Ocorrencia.Desfecho;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** O que aconteceu nas últimas semanas, para contar sem espalhar contas por aí. */
public final class Ocorrencias {
  /** Basta para as contas de uma regra: duas semanas inteiras e a atual. */
  public static final int DIAS_QUE_CONTAM = 30;
  private static final int VALIDADE_DA_ESPERA = 7;
  private static final int HORAS_DA_MESMA_NOITE = 6;

  private final List<Ocorrencia> lista;
  private final LocalDateTime agora;

  public Ocorrencias(Collection<Ocorrencia> lista, LocalDateTime agora) {
    this.lista = List.copyOf(lista);
    this.agora = agora;
  }

  /**
   * Que vez é esta. Adiar conta por item, em qualquer dia; o resto conta no dia ou na noite. O que a pessoa
   * segurou não entra.
   */
  int vez(Impulso impulso) {
    long antes =
        lista.stream()
            .filter(vez -> vez.momento() == impulso.momento())
            .filter(vez -> !vez.foi(Desfecho.SEGUIDA) && !vez.foi(Desfecho.SUGESTAO_RECUSADA))
            .filter(
                vez ->
                    impulso.momento() == Momento.ADIAR
                        ? vez.item().equals(impulso.item())
                        : mesmaOcasiao(vez.quando(), impulso.quando()))
            .count();
    return (int) antes + 1;
  }

  /** A noite que passa da meia-noite continua sendo a mesma. */
  private boolean mesmaOcasiao(LocalDateTime antes, LocalDateTime agora) {
    return antes.toLocalDate().equals(agora.toLocalDate())
        || antes.isAfter(agora.minusHours(HORAS_DA_MESMA_NOITE));
  }

  /** Já esperou o que tinha combinado para este mesmo item. */
  boolean jaEsperou(Impulso impulso, int minutos) {
    return impulso.item().isPresent()
        && lista.stream()
            .filter(vez -> vez.momento() == impulso.momento() && vez.foi(Desfecho.SEGUIDA))
            .filter(vez -> vez.item().equals(impulso.item()))
            .filter(vez -> vez.quando().isAfter(agora.minusDays(VALIDADE_DA_ESPERA)))
            .anyMatch(vez -> !vez.quando().plusMinutes(minutos).isAfter(impulso.quando()));
  }

  public int naSemana(Id regra, Desfecho desfecho) {
    return naSemana(regra, desfecho, segunda());
  }

  int naSemana(Id regra, Desfecho desfecho, LocalDate comeca) {
    return (int)
        entre(comeca, comeca.plusDays(7))
            .filter(vez -> vez.daRegra(regra) && vez.foi(desfecho))
            .count();
  }

  LocalDate hoje() {
    return agora.toLocalDate();
  }

  /** As exceções voltam na segunda e não se acumulam. */
  LocalDate segunda() {
    return hoje().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
  }

  List<Ocorrencia> recentes(Momento momento, Desfecho desfecho, int dias) {
    return entre(hoje().minusDays(dias - 1L), LocalDate.MAX)
        .filter(vez -> vez.momento() == momento && vez.foi(desfecho))
        .collect(Collectors.toList());
  }

  private Stream<Ocorrencia> entre(LocalDate inicio, LocalDate fim) {
    return lista.stream()
        .filter(
            vez ->
                !vez.quando().toLocalDate().isBefore(inicio)
                    && vez.quando().toLocalDate().isBefore(fim));
  }
}

package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.TipoDeItem;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Optional;

/** Primeiro o que chegou na hora; depois, uma tarefa que cabe no tempo livre. */
public final class ProximaAcaoService {
  private static final Comparator<ItemDoDia> ORDEM =
      Comparator.comparing((ItemDoDia item) -> item.item().plano().detalhes().prioridade())
          .thenComparing(
              item -> item.item().plano().detalhes().prazo().orElse(LocalDate.MAX));

  public Optional<ProximaAcao> escolher(Dia dia, LocalDateTime agora) {
    return chegou(dia, agora).or(() -> cabeAgora(dia, agora));
  }

  private Optional<ProximaAcao> chegou(Dia dia, LocalDateTime agora) {
    return dia.daquiParaFrente(agora).stream()
        .filter(item -> !item.interrompe().orElseThrow().isAfter(agora))
        .findFirst()
        .map(item -> new ProximaAcao(item, ProximaAcao.Motivo.CHEGOU));
  }

  private Optional<ProximaAcao> cabeAgora(Dia dia, LocalDateTime agora) {
    var livreAte = dia.livreAte(agora);
    return dia.quandoDer().stream()
        .filter(item -> item.tipo() == TipoDeItem.TAREFA)
        .filter(item -> cabe(item, agora, livreAte))
        .min(ORDEM)
        .map(item -> new ProximaAcao(item, ProximaAcao.Motivo.CABE_AGORA));
  }

  /** Sem estimativa, a tarefa pode ao menos começar. */
  private boolean cabe(ItemDoDia item, LocalDateTime agora, Optional<LocalDateTime> livreAte) {
    int minutos = item.item().plano().detalhes().minutos();
    return livreAte.isEmpty()
        || minutos <= Duration.between(agora, livreAte.get()).toMinutes();
  }
}

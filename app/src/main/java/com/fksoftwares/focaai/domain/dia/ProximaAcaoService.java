package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.TipoDeItem;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Primeiro o que chegou na hora; depois, a tarefa mais relevante que cabe no tempo livre. A que a
 * pessoa escolheu para hoje aparece mesmo sem caber inteira.
 */
public final class ProximaAcaoService {
  public Optional<ProximaAcao> escolher(Dia dia, LocalDateTime agora) {
    return chegou(dia, agora)
        .or(() -> fimDaNoite(dia, agora))
        .or(() -> cabeAgora(dia, agora));
  }

  private Optional<ProximaAcao> chegou(Dia dia, LocalDateTime agora) {
    return dia.daquiParaFrente(agora).stream()
        .filter(item -> !item.interrompe().orElseThrow().isAfter(agora))
        .findFirst()
        .map(item -> new ProximaAcao(item, ProximaAcao.Motivo.CHEGOU));
  }

  private Optional<ProximaAcao> fimDaNoite(Dia dia, LocalDateTime agora) {
    return dia.daNoiteAnterior(agora).stream()
        .findFirst()
        .map(item -> new ProximaAcao(item, ProximaAcao.Motivo.FIM_DA_NOITE));
  }

  private Optional<ProximaAcao> cabeAgora(Dia dia, LocalDateTime agora) {
    var livreAte = dia.livreAte(agora);
    return dia.quandoDer().stream()
        .filter(item -> item.tipo() == TipoDeItem.TAREFA)
        .filter(
            item ->
                item.relevancia() == Relevancia.ESCOLHIDA || cabe(item, agora, livreAte))
        .min(ItemDoDia.POR_RELEVANCIA)
        .map(item -> new ProximaAcao(item, ProximaAcao.Motivo.CABE_AGORA));
  }

  /** Sem estimativa, a tarefa pode ao menos começar. */
  private boolean cabe(ItemDoDia item, LocalDateTime agora, Optional<LocalDateTime> livreAte) {
    int minutos = item.item().plano().detalhes().minutos();
    return livreAte.isEmpty()
        || minutos <= Duration.between(agora, livreAte.get()).toMinutes();
  }
}

package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** O que ainda é flexível hoje. Nada sai do lugar sem a pessoa escolher. */
public final class Replanejamento {
  private final LocalDateTime agora;
  private final Optional<LocalDateTime> livreAte;
  private final List<ItemDoDia> itens;

  public Replanejamento(
      LocalDateTime agora, Optional<LocalDateTime> livreAte, List<ItemDoDia> itens) {
    this.agora = agora;
    this.livreAte = livreAte;
    this.itens = itens;
  }

  public Optional<LocalDateTime> livreAte() {
    return livreAte;
  }

  public List<ItemDoDia> itens() {
    return itens;
  }

  public boolean cabeAgora(ItemDoDia item) {
    int minutos = item.item().plano().detalhes().minutos();
    return livreAte.isEmpty() || minutos <= Duration.between(agora, livreAte.get()).toMinutes();
  }
}

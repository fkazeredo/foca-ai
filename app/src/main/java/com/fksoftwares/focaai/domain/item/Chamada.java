package com.fksoftwares.focaai.domain.item;

import java.time.LocalDateTime;

/** Um momento em que o item procura a pessoa. */
public final class Chamada {
  private final Passo passo;
  private final LocalDateTime quando;

  Chamada(Passo passo, LocalDateTime quando) {
    this.passo = passo;
    this.quando = quando;
  }

  public Passo passo() {
    return passo;
  }

  public LocalDateTime quando() {
    return quando;
  }

  /** A mesma pergunta em outra hora. */
  public Chamada em(LocalDateTime nova) {
    return new Chamada(passo, nova);
  }
}

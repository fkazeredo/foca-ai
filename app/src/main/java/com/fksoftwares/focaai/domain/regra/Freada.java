package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.shared.Id;

/** A regra no momento em que ela vale: o que foi combinado e que saídas ainda existem. */
public final class Freada {
  public enum Saida {
    /** Ainda há exceção nesta semana. */
    EXCECAO,
    /** Acabaram, mas o app não tem como impedir: registra. */
    MESMO_ASSIM,
    /** Acabaram, e o botão é do app: ele não aparece. */
    NENHUMA
  }

  private final Id regra;
  private final Termos termos;
  private final Saida saida;
  private final int restantes;
  private final int seguidas;
  private final boolean aceitaImprevisto;

  Freada(
      Id regra,
      Termos termos,
      Saida saida,
      int restantes,
      int seguidas,
      boolean aceitaImprevisto) {
    this.regra = regra;
    this.termos = termos;
    this.saida = saida;
    this.restantes = restantes;
    this.seguidas = seguidas;
    this.aceitaImprevisto = aceitaImprevisto;
  }

  public Id regra() {
    return regra;
  }

  public Termos termos() {
    return termos;
  }

  public Saida saida() {
    return saida;
  }

  /** Exceções que ainda cabem nesta semana. */
  public int restantes() {
    return restantes;
  }

  /** Quantas vezes a pessoa seguiu esta regra na semana. */
  public int seguidas() {
    return seguidas;
  }

  public boolean aceitaImprevisto() {
    return aceitaImprevisto;
  }
}

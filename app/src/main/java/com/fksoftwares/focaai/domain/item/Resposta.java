package com.fksoftwares.focaai.domain.item;

import java.util.Optional;

/** Um botão da conversa: muda algo agora ou leva a outra pergunta. */
public final class Resposta {
  private final String rotulo;
  private final Acao acao;
  private final Passo proximo;

  private Resposta(String rotulo, Acao acao, Passo proximo) {
    this.rotulo = rotulo;
    this.acao = acao;
    this.proximo = proximo;
  }

  static Resposta que(String rotulo, Acao acao) {
    return new Resposta(rotulo, acao, null);
  }

  static Resposta leva(String rotulo, Passo proximo) {
    return new Resposta(rotulo, Acao.NENHUMA, proximo);
  }

  /** Remonta a resposta que viajou pela notificação. */
  public static Resposta reconstituir(String rotulo, Acao acao, Passo proximo) {
    return new Resposta(rotulo, acao, proximo);
  }

  public String rotulo() {
    return rotulo;
  }

  public Acao acao() {
    return acao;
  }

  public Optional<Passo> proximo() {
    return Optional.ofNullable(proximo);
  }
}

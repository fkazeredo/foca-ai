package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.Optional;

/** Um botão da conversa: muda algo agora ou leva a outra pergunta. */
public final class Resposta {
  private final Texto rotulo;
  private final Acao acao;
  private final Passo proximo;
  private final boolean temRegra;

  private Resposta(Texto rotulo, Acao acao, Passo proximo, boolean temRegra) {
    this.rotulo = rotulo;
    this.acao = acao;
    this.proximo = proximo;
    this.temRegra = temRegra;
  }

  static Resposta que(Frase rotulo, Acao acao) {
    return new Resposta(Texto.de(rotulo), acao, null, false);
  }

  static Resposta que(Texto rotulo, Acao acao) {
    return new Resposta(rotulo, acao, null, false);
  }

  static Resposta leva(Frase rotulo, Passo proximo) {
    return new Resposta(Texto.de(rotulo), Acao.NENHUMA, proximo, false);
  }

  /** Remonta a resposta que viajou pela notificação. O rótulo já foi lido. */
  public static Resposta reconstituir(Acao acao, Passo proximo) {
    return new Resposta(Texto.livre(""), acao, proximo, false);
  }

  public Texto rotulo() {
    return rotulo;
  }

  public Acao acao() {
    return acao;
  }

  /** O mesmo botão, que agora abre a regra antes de agir. */
  Resposta comRegra() {
    return new Resposta(rotulo, acao, proximo, true);
  }

  public boolean temRegra() {
    return temRegra;
  }

  public Optional<Passo> proximo() {
    return Optional.ofNullable(proximo);
  }
}

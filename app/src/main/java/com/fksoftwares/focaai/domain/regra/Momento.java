package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.List;

/** A hora em que um impulso aparece. Os quatro primeiros a pessoa conta; os outros o app vê. */
public enum Momento {
  COMPRAR(0, Atitude.ESPERAR),
  GASTAR_MAIS(0, Atitude.ENCERRAR, Atitude.OUTRA_COISA),
  RESPONDER(0, Atitude.ESPERAR),
  DESISTIR(0, Atitude.ESPERAR, Atitude.OUTRA_COISA),
  LAZER(2, Atitude.OUTRA_COISA),
  DORMIR(2, Atitude.OUTRA_COISA),
  ADIAR(2, Atitude.PRIMEIRO_PASSO, Atitude.OUTRA_COISA),
  PARAR_FOCO(2, Atitude.MAIS_CINCO, Atitude.OUTRA_COISA);

  private final int excecoesIniciais;
  private final List<Atitude> atitudes;

  Momento(int excecoesIniciais, Atitude... atitudes) {
    this.excecoesIniciais = excecoesIniciais;
    this.atitudes = List.of(atitudes);
  }

  /** A primeira é a que já vem escolhida. */
  public List<Atitude> atitudes() {
    return atitudes;
  }

  /** Onde a regra só adia, esperar já basta: a exceção não faz falta. */
  int excecoesIniciais() {
    return excecoesIniciais;
  }

  public boolean temValor() {
    return this == COMPRAR || this == GASTAR_MAIS;
  }

  /** O app percebe sozinho e sabe quantas vezes já aconteceu. */
  public boolean contaVezes() {
    return ordinal() >= LAZER.ordinal();
  }

  public Texto texto() {
    return Texto.de(Frase.valueOf("MOMENTO_" + name()));
  }
}

package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import java.util.Optional;

/** O que o app já sabe e a pessoa não precisa contar de novo. */
public final class Contexto {
  final Optional<Regra> regra;
  final Optional<Dinheiro> disponivelNaRua;
  final Retrospecto retrospecto;
  final int diasDeEspera;

  private Contexto(
      Optional<Regra> regra,
      Optional<Dinheiro> disponivelNaRua,
      Retrospecto retrospecto,
      int diasDeEspera) {
    this.regra = regra;
    this.disponivelNaRua = disponivelNaRua;
    this.retrospecto = retrospecto;
    this.diasDeEspera = diasDeEspera;
  }

  public static Contexto de(Optional<Regra> regra, Retrospecto retrospecto) {
    return new Contexto(regra, Optional.empty(), retrospecto, 0);
  }

  /** @param disponivel quanto ainda cabe no limite do Modo Rua, quando ele está ligado */
  public Contexto naRua(Optional<Dinheiro> disponivel) {
    return new Contexto(regra, disponivel, retrospecto, diasDeEspera);
  }

  /** @param dias quanto a pessoa já esperou por esta mesma decisão */
  public Contexto tendoEsperado(int dias) {
    return new Contexto(regra, disponivelNaRua, retrospecto, dias);
  }

  boolean jaEsperou() {
    return diasDeEspera > 0;
  }

  /** A regra que ainda não foi cumprida. */
  Optional<Regra> regraAberta() {
    return regra.filter(combinada -> combinada.dias() > diasDeEspera);
  }
}

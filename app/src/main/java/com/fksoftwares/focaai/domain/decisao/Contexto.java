package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import java.util.Optional;

/** O que o app já sabe e a pessoa não precisa contar de novo. */
public final class Contexto {
  private static final int UM_DIA = 24 * 60;

  final Optional<Termos> regra;
  final Optional<Dinheiro> disponivelNaRua;
  final Retrospecto retrospecto;
  final int minutosDeEspera;

  private Contexto(
      Optional<Termos> regra,
      Optional<Dinheiro> disponivelNaRua,
      Retrospecto retrospecto,
      int minutosDeEspera) {
    this.regra = regra;
    this.disponivelNaRua = disponivelNaRua;
    this.retrospecto = retrospecto;
    this.minutosDeEspera = minutosDeEspera;
  }

  public static Contexto de(Optional<Termos> regra, Retrospecto retrospecto) {
    return new Contexto(regra, Optional.empty(), retrospecto, 0);
  }

  /** @param disponivel quanto ainda cabe no limite do Modo Rua, quando ele está ligado */
  public Contexto naRua(Optional<Dinheiro> disponivel) {
    return new Contexto(regra, disponivel, retrospecto, minutosDeEspera);
  }

  /** @param minutos quanto a pessoa já esperou por esta mesma decisão */
  public Contexto tendoEsperado(int minutos) {
    return new Contexto(regra, disponivelNaRua, retrospecto, minutos);
  }

  /** Uma noite, ou o que a regra pedia. */
  boolean jaEsperou() {
    return minutosDeEspera >= regra.map(Termos::espera).filter(minutos -> minutos > 0).orElse(UM_DIA);
  }

  /** A regra que pede uma espera que ainda não aconteceu. */
  Optional<Termos> regraAberta() {
    return regra.filter(combinada -> combinada.espera() > minutosDeEspera);
  }
}

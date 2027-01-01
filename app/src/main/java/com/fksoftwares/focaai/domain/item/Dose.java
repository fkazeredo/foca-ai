package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.math.BigDecimal;
import java.util.List;

/** O que a pessoa toma de cada vez. Tamanhos diferentes se somam para chegar ao total. */
public final class Dose {
  private static final Dose NENHUMA = new Dose(List.of());

  private final List<Porcao> porcoes;

  private Dose(List<Porcao> porcoes) {
    long tamanhos = porcoes.stream().map(Porcao::miligramas).distinct().count();
    exigir(tamanhos == porcoes.size(), Frase.ERRO_DOSE_REPETIDA);
    this.porcoes = List.copyOf(porcoes);
  }

  public static Dose nenhuma() {
    return NENHUMA;
  }

  public static Dose de(List<Porcao> porcoes) {
    return porcoes.isEmpty() ? NENHUMA : new Dose(porcoes);
  }

  public boolean informada() {
    return !porcoes.isEmpty();
  }

  public List<Porcao> porcoes() {
    return porcoes;
  }

  /** Zero quando os miligramas não foram ditos. */
  public BigDecimal total() {
    return porcoes.stream().map(Porcao::total).reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  @Override
  public boolean equals(Object outra) {
    return outra instanceof Dose && ((Dose) outra).porcoes.equals(porcoes);
  }

  @Override
  public int hashCode() {
    return porcoes.hashCode();
  }
}

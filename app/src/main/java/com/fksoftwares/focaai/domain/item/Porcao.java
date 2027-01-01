package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.math.BigDecimal;

/** Parte de uma dose: 2 comprimidos de 75 mg, por exemplo. */
public final class Porcao {
  public static final int MAIS_UNIDADES = 20;

  private final BigDecimal miligramas;
  private final int unidades;

  /** @param miligramas de cada unidade; zero quando a pessoa não disse */
  public Porcao(BigDecimal miligramas, int unidades) {
    exigir(miligramas.signum() >= 0, Frase.ERRO_DOSE);
    exigir(unidades >= 1 && unidades <= MAIS_UNIDADES, Frase.ERRO_DOSE);
    this.miligramas = miligramas.signum() == 0 ? BigDecimal.ZERO : miligramas.stripTrailingZeros();
    this.unidades = unidades;
  }

  public BigDecimal miligramas() {
    return miligramas;
  }

  public int unidades() {
    return unidades;
  }

  public BigDecimal total() {
    return miligramas.multiply(BigDecimal.valueOf(unidades));
  }

  @Override
  public boolean equals(Object outra) {
    return outra instanceof Porcao
        && ((Porcao) outra).miligramas.equals(miligramas)
        && ((Porcao) outra).unidades == unidades;
  }

  @Override
  public int hashCode() {
    return miligramas.hashCode() * 31 + unidades;
  }
}

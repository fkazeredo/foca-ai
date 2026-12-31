package com.fksoftwares.focaai.domain.saida;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;

public final class Gasto {
  private final Id recibo;
  private final Dinheiro valor;

  public Gasto(Id recibo, Dinheiro valor) {
    exigir(valor.positivo(), "Informe um valor maior que zero");
    this.recibo = recibo;
    this.valor = valor;
  }

  public Id recibo() {
    return recibo;
  }

  public Dinheiro valor() {
    return valor;
  }
}

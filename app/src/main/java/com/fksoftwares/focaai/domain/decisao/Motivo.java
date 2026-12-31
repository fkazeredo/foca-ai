package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.shared.Texto;

/** Um fato que pesa na decisão, com o texto que o devolve para a pessoa. */
final class Motivo {
  private final Texto texto;
  private final Peso peso;

  Motivo(Texto texto, Peso peso) {
    this.texto = texto;
    this.peso = peso;
  }

  Texto texto() {
    return texto;
  }

  Peso peso() {
    return peso;
  }
}

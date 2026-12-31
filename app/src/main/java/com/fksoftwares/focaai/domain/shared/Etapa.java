package com.fksoftwares.focaai.domain.shared;

public final class Etapa {
  private final String texto;
  private final boolean feita;

  public Etapa(String texto, boolean feita) {
    this.texto = new Titulo(texto).texto();
    this.feita = feita;
  }

  public String texto() {
    return texto;
  }

  public boolean feita() {
    return feita;
  }

  Etapa alternada() {
    return new Etapa(texto, !feita);
  }
}

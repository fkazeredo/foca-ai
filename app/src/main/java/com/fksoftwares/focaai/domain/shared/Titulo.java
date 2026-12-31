package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

public final class Titulo {
  private static final int LIMITE = 160;
  private final String texto;

  public Titulo(String texto) {
    this.texto = texto.trim();
    exigir(!this.texto.isEmpty(), "Escreva um título");
    exigir(this.texto.length() <= LIMITE, "Use um título com até " + LIMITE + " letras");
  }

  public String texto() {
    return texto;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Titulo && ((Titulo) outro).texto.equals(texto);
  }

  @Override
  public int hashCode() {
    return texto.hashCode();
  }
}

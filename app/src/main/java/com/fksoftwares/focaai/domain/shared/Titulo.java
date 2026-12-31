package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

public final class Titulo {
  private static final int LIMITE = 160;
  private final String texto;

  public Titulo(String texto) {
    this.texto = texto.trim();
    exigir(!this.texto.isEmpty(), Frase.ERRO_SEM_TITULO);
    exigir(this.texto.length() <= LIMITE, Frase.ERRO_TITULO_LONGO, LIMITE);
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

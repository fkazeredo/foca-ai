package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

/** Mensagem curta de rodapé, com desfazer quando faz sentido. */
public final class Recado {
  private final String texto;
  private final Runnable desfazer;

  Recado(String texto, Runnable desfazer) {
    this.texto = texto;
    this.desfazer = desfazer;
  }

  public String texto() {
    return texto;
  }

  public Runnable desfazer() {
    return desfazer;
  }
}

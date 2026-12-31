package com.fksoftwares.focaai.domain.item;

import java.util.List;

/** Uma pergunta por vez, com respostas que cabem em botões. */
public final class Conversa {
  private final String titulo;
  private final String apoio;
  private final List<Resposta> respostas;

  Conversa(String titulo, String apoio, List<Resposta> respostas) {
    this.titulo = titulo;
    this.apoio = apoio;
    this.respostas = List.copyOf(respostas);
  }

  public String titulo() {
    return titulo;
  }

  public String apoio() {
    return apoio;
  }

  public List<Resposta> respostas() {
    return respostas;
  }
}

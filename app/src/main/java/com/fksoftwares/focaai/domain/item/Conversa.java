package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.List;

/** Uma pergunta por vez, com respostas que cabem em botões. */
public final class Conversa {
  private final Texto titulo;
  private final Texto apoio;
  private final List<Resposta> respostas;

  Conversa(Texto titulo, Texto apoio, List<Resposta> respostas) {
    this.titulo = titulo;
    this.apoio = apoio;
    this.respostas = List.copyOf(respostas);
  }

  public Texto titulo() {
    return titulo;
  }

  public Texto apoio() {
    return apoio;
  }

  public List<Resposta> respostas() {
    return respostas;
  }
}

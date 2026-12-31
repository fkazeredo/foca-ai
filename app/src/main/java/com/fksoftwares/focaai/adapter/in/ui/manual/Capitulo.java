package com.fksoftwares.focaai.adapter.in.ui.manual;

import java.util.List;

public final class Capitulo {
  private final String titulo;
  private final List<Bloco> blocos;

  Capitulo(String titulo, List<Bloco> blocos) {
    this.titulo = titulo;
    this.blocos = List.copyOf(blocos);
  }

  public String titulo() {
    return titulo;
  }

  public List<Bloco> blocos() {
    return blocos;
  }
}

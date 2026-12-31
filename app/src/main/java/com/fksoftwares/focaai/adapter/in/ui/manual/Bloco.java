package com.fksoftwares.focaai.adapter.in.ui.manual;

import java.util.List;

/** Um pedaço de um capítulo, já separado do jeito que a tela desenha. */
public final class Bloco {
  /** Em uma tabela, a primeira linha é o cabeçalho. Nos outros, cada linha tem um texto só. */
  public enum Tipo {
    PARAGRAFO,
    SUBTITULO,
    MARCADORES,
    NUMEROS,
    TABELA
  }

  private final Tipo tipo;
  private final List<List<String>> linhas;

  Bloco(Tipo tipo, List<List<String>> linhas) {
    this.tipo = tipo;
    this.linhas = List.copyOf(linhas);
  }

  public Tipo tipo() {
    return tipo;
  }

  public List<List<String>> linhas() {
    return linhas;
  }

  public String texto() {
    return linhas.get(0).get(0);
  }
}

package com.fksoftwares.focaai.domain.item;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** As divisões usadas para achar e anotar qualquer coisa. */
public enum Grupo {
  FAZER("Fazer"),
  IR("Ir"),
  LEMBRAR("Lembrar"),
  CUIDAR("Cuidar de mim"),
  GUARDAR("Guardar");

  private final String nome;

  Grupo(String nome) {
    this.nome = nome;
  }

  public String nome() {
    return nome;
  }

  public List<TipoDeItem> tipos() {
    return Arrays.stream(TipoDeItem.values())
        .filter(tipo -> tipo.grupo() == this)
        .collect(Collectors.toList());
  }
}

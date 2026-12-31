package com.fksoftwares.focaai.domain.item;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** As divisões usadas para achar e anotar qualquer coisa. */
public enum Grupo {
  FAZER,
  AGENDA,
  LEMBRAR,
  CUIDAR,
  PARA_DEPOIS;

  public List<TipoDeItem> tipos() {
    return Arrays.stream(TipoDeItem.values())
        .filter(tipo -> tipo.grupo() == this)
        .collect(Collectors.toList());
  }
}

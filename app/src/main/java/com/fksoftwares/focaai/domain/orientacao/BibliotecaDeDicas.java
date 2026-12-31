package com.fksoftwares.focaai.domain.orientacao;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Quantas orientações existem para cada situação. Os textos ficam nos recursos, por idioma. */
public final class BibliotecaDeDicas {
  private static final Map<Situacao, Integer> QUANTIDADES =
      Map.of(
          Situacao.COMECAR, 15,
          Situacao.PRIORIDADES, 15,
          Situacao.DISTRACAO, 15,
          Situacao.IMPULSO, 20,
          Situacao.ROTINA, 15,
          Situacao.TEMPO, 10,
          Situacao.PAUSA, 10,
          Situacao.NOITE, 10,
          Situacao.RETOMADA, 10);

  private BibliotecaDeDicas() {}

  public static List<Dica> sobre(Situacao situacao) {
    return IntStream.range(0, QUANTIDADES.get(situacao))
        .mapToObj(numero -> new Dica(situacao, numero))
        .collect(Collectors.toList());
  }
}

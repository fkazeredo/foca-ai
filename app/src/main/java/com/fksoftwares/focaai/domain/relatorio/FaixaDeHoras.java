package com.fksoftwares.focaai.domain.relatorio;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** A hora do meio e os extremos. O dia começa ao meio-dia: 23:50 vem antes de 0:10. */
public final class FaixaDeHoras {
  private static final int MEIO_DIA = 12 * 60;
  private static final int UM_DIA = 24 * 60;

  private final List<Integer> minutos;

  private FaixaDeHoras(List<Integer> minutos) {
    this.minutos = minutos;
  }

  public static Optional<FaixaDeHoras> de(List<LocalTime> horas) {
    if (horas.isEmpty()) return Optional.empty();
    return Optional.of(
        new FaixaDeHoras(
            horas.stream()
                .map(hora -> Math.floorMod(hora.toSecondOfDay() / 60 - MEIO_DIA, UM_DIA))
                .sorted()
                .collect(Collectors.toList())));
  }

  public LocalTime meio() {
    int centro = minutos.size() / 2;
    return hora(
        minutos.size() % 2 == 1
            ? minutos.get(centro)
            : (minutos.get(centro - 1) + minutos.get(centro)) / 2);
  }

  public LocalTime primeira() {
    return hora(minutos.get(0));
  }

  public LocalTime ultima() {
    return hora(minutos.get(minutos.size() - 1));
  }

  public int quantas() {
    return minutos.size();
  }

  private static LocalTime hora(int minutos) {
    return LocalTime.ofSecondOfDay((minutos + MEIO_DIA) % UM_DIA * 60L);
  }
}

package com.fksoftwares.focaai.domain.shared;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** O dia só vira às 4 da manhã: o que acontece à 1h ainda pertence à noite anterior. */
public final class Virada {
  private static final LocalTime HORA = LocalTime.of(4, 0);

  private Virada() {}

  /** A que dia pertence um instante. */
  public static LocalDate dia(LocalDateTime instante) {
    return dia(instante.toLocalDate(), instante.toLocalTime());
  }

  public static LocalDate dia(LocalDate data, LocalTime hora) {
    return hora.isBefore(HORA) ? data.minusDays(1) : data;
  }

  /** Quando, no calendário, cai uma hora daquele dia. */
  public static LocalDateTime momento(LocalDate dia, LocalTime hora) {
    return (hora.isBefore(HORA) ? dia.plusDays(1) : dia).atTime(hora);
  }
}

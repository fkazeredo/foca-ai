package com.fksoftwares.focaai.domain.shared;

import java.time.LocalTime;

/**
 * As horas entre a meia-noite e o começo da manhã. O dia vira à meia-noite; isto só serve para
 * saber o que é o fim de uma noite, como dormir à 1:00.
 */
public final class Madrugada {
  private static final LocalTime TARDE = LocalTime.of(13, 0);
  public static final LocalTime FIM = LocalTime.of(4, 0);

  private Madrugada() {}

  public static boolean contem(LocalTime hora) {
    return hora.isBefore(FIM);
  }

  /** À tarde e à noite, a hora é do próprio dia, e a pergunta nem aparece. */
  public static boolean pode(LocalTime hora) {
    return hora != null && hora.isBefore(TARDE);
  }
}

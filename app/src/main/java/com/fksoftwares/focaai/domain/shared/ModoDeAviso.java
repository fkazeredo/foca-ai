package com.fksoftwares.focaai.domain.shared;

/** Como um item chama a pessoa quando chega a hora. */
public enum ModoDeAviso {
  SILENCIO,
  PUSH,
  ALARME,
  OS_DOIS;

  public boolean avisa() {
    return this != SILENCIO;
  }

  public boolean toca() {
    return this == ALARME || this == OS_DOIS;
  }

  /** Com os dois, parar o som deixa a notificação na barra. */
  public boolean deixaNotificacao() {
    return this == OS_DOIS;
  }
}

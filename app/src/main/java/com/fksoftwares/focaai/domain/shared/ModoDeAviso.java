package com.fksoftwares.focaai.domain.shared;

public enum ModoDeAviso {
  SILENCIO,
  NOTIFICACAO,
  ALARME;

  public boolean avisa() {
    return this != SILENCIO;
  }
}

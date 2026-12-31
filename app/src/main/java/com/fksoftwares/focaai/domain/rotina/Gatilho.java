package com.fksoftwares.focaai.domain.rotina;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalTime;
import java.util.Optional;

/** O que faz a rotina começar: uma hora fixa, o fim de outra atividade ou nada em especial. */
public final class Gatilho {
  private final LocalTime hora;
  private final Id origem;
  private final int minutosDepois;

  private Gatilho(LocalTime hora, Id origem, int minutosDepois) {
    this.hora = hora;
    this.origem = origem;
    this.minutosDepois = minutosDepois;
  }

  public static Gatilho livre() {
    return new Gatilho(null, null, 0);
  }

  public static Gatilho as(LocalTime hora) {
    return new Gatilho(hora, null, 0);
  }

  public static Gatilho apos(Id origem, int minutosDepois) {
    exigir(minutosDepois >= 0 && minutosDepois <= 720, "Use até 12 horas depois");
    return new Gatilho(null, origem, minutosDepois);
  }

  public Optional<LocalTime> hora() {
    return Optional.ofNullable(hora);
  }

  public Optional<Id> origem() {
    return Optional.ofNullable(origem);
  }

  public int minutosDepois() {
    return minutosDepois;
  }

  boolean dependeDe(Id atividade) {
    return atividade.equals(origem);
  }
}

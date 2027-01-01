package com.fksoftwares.focaai.domain.preferencia;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/** O tempo em que nada faz som nem vibra. O que precisava chegar continua chegando, calado. */
public final class Silencio {
  private final LocalDateTime desde;
  private final LocalDateTime ate;

  private Silencio(LocalDateTime desde, LocalDateTime ate) {
    this.desde = Objects.requireNonNull(desde);
    this.ate = ate;
  }

  /** @param ate nulo para só terminar quando a pessoa desligar */
  public static Silencio ligar(LocalDateTime agora, LocalDateTime ate) {
    exigir(ate == null || ate.isAfter(agora), Frase.ERRO_HORA_PASSOU);
    return new Silencio(agora, ate);
  }

  public static Silencio reconstituir(LocalDateTime desde, LocalDateTime ate) {
    return new Silencio(desde, ate);
  }

  public boolean vale(LocalDateTime agora) {
    return ate == null || agora.isBefore(ate);
  }

  /** Aconteceu enquanto estava tudo calado. */
  public boolean cobre(LocalDateTime quando) {
    return !quando.isBefore(desde) && vale(quando);
  }

  public LocalDateTime desde() {
    return desde;
  }

  public Optional<LocalDateTime> ate() {
    return Optional.ofNullable(ate);
  }
}

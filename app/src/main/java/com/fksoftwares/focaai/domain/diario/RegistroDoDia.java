package com.fksoftwares.focaai.domain.diario;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalInt;

/** Como foi o dia. Campo vazio é ausência de resposta, nunca zero. */
public final class RegistroDoDia {
  public enum Nivel {
    BAIXO,
    MEDIO,
    ALTO
  }

  private final LocalDate dia;
  private final Nivel humor;
  private final Nivel energia;
  private final Integer minutosDeSono;
  private final String nota;

  public RegistroDoDia(
      LocalDate dia, Nivel humor, Nivel energia, Integer minutosDeSono, String nota) {
    exigir(
        minutosDeSono == null || (minutosDeSono >= 0 && minutosDeSono <= 1440),
        Frase.ERRO_SONO);
    exigir(
        humor != null || energia != null || minutosDeSono != null || !nota.isBlank(),
        Frase.ERRO_CAMPO_VAZIO);
    this.dia = dia;
    this.humor = humor;
    this.energia = energia;
    this.minutosDeSono = minutosDeSono;
    this.nota = nota.trim();
  }

  public LocalDate dia() {
    return dia;
  }

  public Optional<Nivel> humor() {
    return Optional.ofNullable(humor);
  }

  public Optional<Nivel> energia() {
    return Optional.ofNullable(energia);
  }

  public OptionalInt minutosDeSono() {
    return minutosDeSono == null ? OptionalInt.empty() : OptionalInt.of(minutosDeSono);
  }

  public String nota() {
    return nota;
  }
}

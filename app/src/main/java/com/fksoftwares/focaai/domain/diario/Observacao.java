package com.fksoftwares.focaai.domain.diario;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;

/** Algo que se quer lembrar de contar ou perguntar a alguém. */
public final class Observacao {
  private final Id id;
  private final LocalDate dia;
  private final String texto;

  public Observacao(Id id, LocalDate dia, String texto) {
    exigir(!texto.isBlank(), Frase.ERRO_OBSERVACAO_VAZIA);
    this.id = id;
    this.dia = dia;
    this.texto = texto.trim();
  }

  public static Observacao nova(LocalDate dia, String texto) {
    return new Observacao(Id.novo(), dia, texto);
  }

  public Id id() {
    return id;
  }

  public LocalDate dia() {
    return dia;
  }

  public String texto() {
    return texto;
  }
}

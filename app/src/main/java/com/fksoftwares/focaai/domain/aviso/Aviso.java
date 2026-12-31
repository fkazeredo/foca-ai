package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;
import java.util.Optional;

/** Algo que precisa chegar à pessoa em um horário. */
public final class Aviso {
  private final TipoDeAviso tipo;
  private final Id origem;
  private final String titulo;
  private final LocalDateTime quando;
  private final Intensidade intensidade;

  public Aviso(
      TipoDeAviso tipo, Id origem, String titulo, LocalDateTime quando, Intensidade intensidade) {
    this.tipo = tipo;
    this.origem = origem;
    this.titulo = titulo;
    this.quando = quando;
    this.intensidade = intensidade;
  }

  /** Dois avisos com a mesma chave são o mesmo aviso. */
  public String chave() {
    return tipo + "|" + (origem == null ? "" : origem) + "|" + quando;
  }

  public TipoDeAviso tipo() {
    return tipo;
  }

  public Optional<Id> origem() {
    return Optional.ofNullable(origem);
  }

  public String titulo() {
    return titulo;
  }

  public LocalDateTime quando() {
    return quando;
  }

  public Intensidade intensidade() {
    return intensidade;
  }
}

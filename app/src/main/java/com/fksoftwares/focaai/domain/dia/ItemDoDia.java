package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/** Visão única de tarefa, rotina ou compromisso dentro de um dia. */
public final class ItemDoDia {
  public enum Tipo {
    TAREFA,
    ROTINA,
    COMPROMISSO
  }

  private final Tipo tipo;
  private final Id id;
  private final LocalDate dia;
  private final String titulo;
  private final LocalDateTime comeca;
  private final LocalDateTime termina;
  private final LocalDateTime sai;
  private final String proximoPasso;
  private final Prioridade prioridade;
  private final boolean fixado;
  private final boolean feito;

  ItemDoDia(
      Tipo tipo,
      Id id,
      LocalDate dia,
      String titulo,
      LocalDateTime comeca,
      LocalDateTime termina,
      LocalDateTime sai,
      String proximoPasso,
      Prioridade prioridade,
      boolean fixado,
      boolean feito) {
    this.tipo = tipo;
    this.id = id;
    this.dia = dia;
    this.titulo = titulo;
    this.comeca = comeca;
    this.termina = termina;
    this.sai = sai;
    this.proximoPasso = proximoPasso;
    this.prioridade = prioridade;
    this.fixado = fixado;
    this.feito = feito;
  }

  public Tipo tipo() {
    return tipo;
  }

  public Id id() {
    return id;
  }

  public LocalDate dia() {
    return dia;
  }

  public String titulo() {
    return titulo;
  }

  public Optional<LocalDateTime> comeca() {
    return Optional.ofNullable(comeca);
  }

  public Optional<LocalDateTime> termina() {
    return Optional.ofNullable(termina);
  }

  /** Presente quando o compromisso tem trajeto. */
  public Optional<LocalDateTime> sai() {
    return Optional.ofNullable(sai);
  }

  public Optional<String> proximoPasso() {
    return Optional.ofNullable(proximoPasso);
  }

  public Prioridade prioridade() {
    return prioridade;
  }

  public boolean fixado() {
    return fixado;
  }

  public boolean feito() {
    return feito;
  }
}

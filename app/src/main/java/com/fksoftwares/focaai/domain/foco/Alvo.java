package com.fksoftwares.focaai.domain.foco;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.Optional;

/** Em que a sessão está trabalhando. */
public final class Alvo {
  public enum Tipo {
    LIVRE,
    TAREFA,
    ROTINA
  }

  private final Tipo tipo;
  private final Id item;
  private final LocalDate dia;

  private Alvo(Tipo tipo, Id item, LocalDate dia) {
    this.tipo = tipo;
    this.item = item;
    this.dia = dia;
  }

  public static Alvo livre() {
    return new Alvo(Tipo.LIVRE, null, null);
  }

  public static Alvo tarefa(Id tarefa) {
    return new Alvo(Tipo.TAREFA, tarefa, null);
  }

  public static Alvo rotina(Id rotina, LocalDate dia) {
    return new Alvo(Tipo.ROTINA, rotina, dia);
  }

  public Tipo tipo() {
    return tipo;
  }

  public Optional<Id> item() {
    return Optional.ofNullable(item);
  }

  public Optional<LocalDate> dia() {
    return Optional.ofNullable(dia);
  }
}

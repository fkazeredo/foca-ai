package com.fksoftwares.focaai.domain.historico;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/** O que estava no plano de um dia quando ele terminou. Mudar a rotina depois não muda isto. */
public final class Planejado {
  private final LocalDate dia;
  private final Id item;
  private final String titulo;
  private final String assunto;
  private final String rotina;
  private final LocalDateTime previsto;
  private final int minutos;
  private final boolean repete;

  /**
   * @param assunto o tipo do item
   * @param rotina o nome da rotina, ou vazio
   * @param previsto nulo quando não tinha hora
   */
  public Planejado(
      LocalDate dia,
      Id item,
      String titulo,
      String assunto,
      String rotina,
      LocalDateTime previsto,
      int minutos,
      boolean repete) {
    this.dia = Objects.requireNonNull(dia);
    this.item = Objects.requireNonNull(item);
    this.titulo = Objects.requireNonNull(titulo);
    this.assunto = Objects.requireNonNull(assunto);
    this.rotina = Objects.requireNonNull(rotina);
    this.previsto = previsto;
    this.minutos = minutos;
    this.repete = repete;
  }

  /** O que foi respondido sem constar do plano daquele dia, como algo que ficou de outro. */
  public static Planejado semPlano(Registro registro) {
    return new Planejado(
        registro.doDia(),
        registro.referencia().orElse(registro.id()),
        registro.titulo(),
        registro.assunto(),
        "",
        null,
        0,
        true);
  }

  public LocalDate dia() {
    return dia;
  }

  public Id item() {
    return item;
  }

  public String titulo() {
    return titulo;
  }

  public String assunto() {
    return assunto;
  }

  public String rotina() {
    return rotina;
  }

  public Optional<LocalDateTime> previsto() {
    return Optional.ofNullable(previsto);
  }

  public int minutos() {
    return minutos;
  }

  public boolean repete() {
    return repete;
  }
}

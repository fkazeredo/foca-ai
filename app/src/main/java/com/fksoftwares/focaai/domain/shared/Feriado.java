package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import java.time.LocalDate;
import java.util.Objects;

/** Um dia de feriado ou folga e o nome dele. Os marcados antes da 2.0 podem não ter nome. */
public final class Feriado {
  private final LocalDate dia;
  private final String nome;

  /** Como foi guardado. Para marcar um novo, use {@link #chamado}. */
  public Feriado(LocalDate dia, String nome) {
    this.dia = Objects.requireNonNull(dia);
    this.nome = nome.trim();
  }

  public static Feriado chamado(LocalDate dia, String nome) {
    exigir(!nome.isBlank(), Frase.ERRO_NOME_DO_FERIADO);
    return new Feriado(dia, nome);
  }

  public LocalDate dia() {
    return dia;
  }

  /** Vazio quando a pessoa ainda não disse qual é. */
  public String nome() {
    return nome;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Feriado
        && ((Feriado) outro).dia.equals(dia)
        && ((Feriado) outro).nome.equals(nome);
  }

  @Override
  public int hashCode() {
    return Objects.hash(dia, nome);
  }
}

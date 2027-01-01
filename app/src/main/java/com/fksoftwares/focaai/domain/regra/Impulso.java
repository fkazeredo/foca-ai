package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** O que a pessoa está prestes a fazer. */
public final class Impulso {
  private static final Set<Momento> COM_BOTAO_DO_APP =
      EnumSet.of(Momento.LAZER, Momento.DORMIR, Momento.ADIAR, Momento.DESISTIR);

  private final Momento momento;
  private final Dinheiro valor;
  private final Id item;
  private final LocalDate dia;
  private final LocalDateTime quando;

  private Impulso(
      Momento momento, Dinheiro valor, Id item, LocalDate dia, LocalDateTime quando) {
    this.momento = Objects.requireNonNull(momento);
    this.valor = Objects.requireNonNull(valor);
    this.item = item;
    this.dia = dia;
    this.quando = Objects.requireNonNull(quando);
  }

  public static Impulso de(Momento momento, LocalDateTime quando) {
    return new Impulso(momento, Dinheiro.ZERO, null, null, quando);
  }

  public Impulso custando(Dinheiro novo) {
    return new Impulso(momento, novo, item, dia, quando);
  }

  public Impulso sobre(Id novo, LocalDate doDia) {
    return new Impulso(momento, valor, novo, doDia, quando);
  }

  /** O app só consegue fechar a porta quando o botão é dele. */
  boolean oAppControla() {
    return item != null && COM_BOTAO_DO_APP.contains(momento);
  }

  boolean aceitaImprevisto() {
    return item != null && (momento == Momento.ADIAR || momento == Momento.DESISTIR);
  }

  public Momento momento() {
    return momento;
  }

  public Dinheiro valor() {
    return valor;
  }

  public Optional<Id> item() {
    return Optional.ofNullable(item);
  }

  public Optional<LocalDate> dia() {
    return Optional.ofNullable(dia);
  }

  public LocalDateTime quando() {
    return quando;
  }
}

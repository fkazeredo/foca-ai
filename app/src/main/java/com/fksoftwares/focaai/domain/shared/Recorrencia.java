package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Em que dias algo se repete a partir de uma data inicial. */
public final class Recorrencia {
  private static final int HORIZONTE_EM_DIAS = 366;

  private enum Tipo {
    NENHUMA,
    DIARIA,
    SEMANAL,
    MENSAL,
    ANUAL
  }

  private final Tipo tipo;
  private final Set<DayOfWeek> dias;

  private Recorrencia(Tipo tipo, Set<DayOfWeek> dias) {
    this.tipo = tipo;
    this.dias = Set.copyOf(dias);
  }

  public static Recorrencia nenhuma() {
    return new Recorrencia(Tipo.NENHUMA, Set.of());
  }

  public static Recorrencia diaria() {
    return new Recorrencia(Tipo.DIARIA, Set.of());
  }

  public static Recorrencia mensal() {
    return new Recorrencia(Tipo.MENSAL, Set.of());
  }

  public static Recorrencia anual() {
    return new Recorrencia(Tipo.ANUAL, Set.of());
  }

  public static Recorrencia nosDias(Set<DayOfWeek> dias) {
    exigir(!dias.isEmpty(), Frase.ERRO_DIA_DA_SEMANA);
    return new Recorrencia(Tipo.SEMANAL, dias);
  }

  public static Recorrencia diasUteis() {
    return nosDias(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
  }

  public static Recorrencia de(String codigo) {
    var partes = codigo.split(":");
    switch (Tipo.valueOf(partes[0])) {
      case DIARIA:
        return diaria();
      case MENSAL:
        return mensal();
      case ANUAL:
        return anual();
      case SEMANAL:
        var dias = EnumSet.noneOf(DayOfWeek.class);
        for (char numero : partes[1].toCharArray()) dias.add(DayOfWeek.of(numero - '0'));
        return nosDias(dias);
      default:
        return nenhuma();
    }
  }

  public String codigo() {
    if (tipo != Tipo.SEMANAL) return tipo.name();
    return tipo.name()
        + ":"
        + dias.stream().sorted().map(dia -> "" + dia.getValue()).collect(Collectors.joining());
  }

  public boolean repete() {
    return tipo != Tipo.NENHUMA;
  }

  public boolean todoDia() {
    return tipo == Tipo.DIARIA;
  }

  /** Todo dia ou em certos dias da semana. */
  public boolean porDiaDaSemana() {
    return tipo == Tipo.DIARIA || tipo == Tipo.SEMANAL;
  }

  public boolean todoMes() {
    return tipo == Tipo.MENSAL;
  }

  public boolean todoAno() {
    return tipo == Tipo.ANUAL;
  }

  public Set<DayOfWeek> dias() {
    return dias;
  }

  public boolean ocorre(LocalDate inicio, LocalDate dia) {
    if (dia.isBefore(inicio)) return false;
    switch (tipo) {
      case DIARIA:
        return true;
      case SEMANAL:
        return dias.contains(dia.getDayOfWeek());
      case MENSAL:
        return mesmoDiaDoMes(inicio, dia);
      case ANUAL:
        return dia.getMonth() == inicio.getMonth() && mesmoDiaDoMes(inicio, dia);
      default:
        return dia.equals(inicio);
    }
  }

  /** O dia 31 vira o último dia dos meses mais curtos. */
  private boolean mesmoDiaDoMes(LocalDate inicio, LocalDate dia) {
    return dia.getDayOfMonth() == Math.min(inicio.getDayOfMonth(), dia.lengthOfMonth());
  }

  public Optional<LocalDate> proxima(LocalDate inicio, LocalDate aPartirDe) {
    var dia = aPartirDe.isBefore(inicio) ? inicio : aPartirDe;
    for (int i = 0; i < HORIZONTE_EM_DIAS; i++, dia = dia.plusDays(1))
      if (ocorre(inicio, dia)) return Optional.of(dia);
    return Optional.empty();
  }

  @Override
  public boolean equals(Object outra) {
    return outra instanceof Recorrencia && ((Recorrencia) outra).codigo().equals(codigo());
  }

  @Override
  public int hashCode() {
    return codigo().hashCode();
  }
}

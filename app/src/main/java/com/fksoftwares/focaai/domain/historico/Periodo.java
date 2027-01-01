package com.fksoftwares.focaai.domain.historico;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Periodo {
  public enum Tamanho {
    DIA,
    SEMANA,
    MES,
    ANO
  }

  private final Tamanho tamanho;
  private final LocalDate inicio;
  private final LocalDate fim;

  private Periodo(Tamanho tamanho, LocalDate inicio, LocalDate fim) {
    this.tamanho = tamanho;
    this.inicio = inicio;
    this.fim = fim;
  }

  public static Periodo dia(LocalDate dia) {
    return new Periodo(Tamanho.DIA, dia, dia);
  }

  public static Periodo semana(LocalDate dia) {
    var segunda = dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    return new Periodo(Tamanho.SEMANA, segunda, segunda.plusDays(6));
  }

  public static Periodo mes(LocalDate dia) {
    return new Periodo(
        Tamanho.MES,
        dia.with(TemporalAdjusters.firstDayOfMonth()),
        dia.with(TemporalAdjusters.lastDayOfMonth()));
  }

  public static Periodo ano(LocalDate dia) {
    return new Periodo(
        Tamanho.ANO,
        dia.with(TemporalAdjusters.firstDayOfYear()),
        dia.with(TemporalAdjusters.lastDayOfYear()));
  }

  public static Periodo de(Tamanho tamanho, LocalDate dia) {
    switch (tamanho) {
      case DIA:
        return dia(dia);
      case SEMANA:
        return semana(dia);
      case MES:
        return mes(dia);
      default:
        return ano(dia);
    }
  }

  public Periodo anterior() {
    return de(tamanho, inicio.minusDays(1));
  }

  public Periodo seguinte() {
    return de(tamanho, fim.plusDays(1));
  }

  public Tamanho tamanho() {
    return tamanho;
  }

  public LocalDate inicio() {
    return inicio;
  }

  public LocalDate fim() {
    return fim;
  }

  public boolean contem(LocalDate dia) {
    return !dia.isBefore(inicio) && !dia.isAfter(fim);
  }

  public List<LocalDate> dias() {
    return Stream.iterate(inicio, dia -> dia.plusDays(1))
        .limit(ChronoUnit.DAYS.between(inicio, fim) + 1)
        .collect(Collectors.toList());
  }
}

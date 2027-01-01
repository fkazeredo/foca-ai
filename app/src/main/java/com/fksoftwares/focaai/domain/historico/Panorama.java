package com.fksoftwares.focaai.domain.historico;

import com.fksoftwares.focaai.domain.shared.Feriado;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** O que aconteceu em um período. Descreve, sem dar nota. */
public final class Panorama {
  private final Periodo periodo;
  private final List<Registro> registros;
  private final List<Feriado> feriados;

  private Panorama(Periodo periodo, List<Registro> registros, List<Feriado> feriados) {
    this.periodo = periodo;
    this.registros = registros;
    this.feriados = feriados;
  }

  public static Panorama de(
      Periodo periodo, List<Registro> registros, List<Feriado> feriados) {
    return new Panorama(
        periodo,
        registros.stream()
            .filter(registro -> periodo.contem(registro.dia()))
            .sorted(Comparator.comparing(Registro::quando).reversed())
            .collect(Collectors.toList()),
        feriados.stream()
            .filter(feriado -> periodo.contem(feriado.dia()))
            .collect(Collectors.toList()));
  }

  public Periodo periodo() {
    return periodo;
  }

  /** O que aconteceu. Mudanças no plano ficam só em {@link #todos}. */
  public List<Registro> registros() {
    return registros.stream()
        .filter(registro -> registro.tipo().aparece())
        .collect(Collectors.toList());
  }

  /** Os feriados que já chegaram, para entender por que um dia foi diferente. */
  public List<Feriado> feriados() {
    return feriados;
  }

  public List<Registro> todos() {
    return registros;
  }

  public long segundosEmFoco() {
    return registros.stream()
        .filter(registro -> registro.tipo() == TipoDeRegistro.FOCO)
        .mapToLong(Registro::segundos)
        .sum();
  }

  public long focoEm(LocalDate dia) {
    return registros.stream()
        .filter(registro -> registro.tipo() == TipoDeRegistro.FOCO && registro.dia().equals(dia))
        .mapToLong(Registro::segundos)
        .sum();
  }

  public long quantos(TipoDeRegistro tipo) {
    return registros.stream().filter(registro -> registro.tipo() == tipo).count();
  }
}

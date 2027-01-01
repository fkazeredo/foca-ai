package com.fksoftwares.focaai.domain.historico;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** O que aconteceu em um período. Descreve, sem dar nota. */
public final class Panorama {
  private final Periodo periodo;
  private final List<Registro> registros;

  private Panorama(Periodo periodo, List<Registro> registros) {
    this.periodo = periodo;
    this.registros = registros;
  }

  public static Panorama de(Periodo periodo, List<Registro> registros) {
    return new Panorama(
        periodo,
        registros.stream()
            .filter(registro -> periodo.contem(registro.dia()))
            .sorted(Comparator.comparing(Registro::quando).reversed())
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

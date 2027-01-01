package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarAgendaPort;
import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.util.List;
import java.util.stream.Collectors;

public final class ConsultarAgendaUseCase implements ConsultarAgendaPort {
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final FeriadoRepositoryPort feriados;

  public ConsultarAgendaUseCase(
      ItemRepositoryPort itens, RotinaRepositoryPort rotinas, FeriadoRepositoryPort feriados) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.feriados = feriados;
  }

  @Override
  public List<Dia> consultar(Periodo periodo) {
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    var marcados = feriados.todos();
    return periodo.dias().stream()
        .map(dia -> new Dia(dia, todos, todas).sendoFeriado(marcados.contains(dia)))
        .collect(Collectors.toList());
  }
}

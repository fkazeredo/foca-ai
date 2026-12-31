package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarAgendaPort;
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

  public ConsultarAgendaUseCase(ItemRepositoryPort itens, RotinaRepositoryPort rotinas) {
    this.itens = itens;
    this.rotinas = rotinas;
  }

  @Override
  public List<Dia> consultar(Periodo periodo) {
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    return periodo.dias().stream()
        .map(dia -> new Dia(dia, todos, todas))
        .collect(Collectors.toList());
  }
}

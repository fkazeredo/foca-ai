package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.Achado;
import com.fksoftwares.focaai.application.port.in.ConsultarAgendaPort;
import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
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
  private final RelogioPort relogio;

  public ConsultarAgendaUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      FeriadoRepositoryPort feriados,
      RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.feriados = feriados;
    this.relogio = relogio;
  }

  @Override
  public List<Dia> consultar(Periodo periodo) {
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    var marcados = feriados.todos();
    return periodo.dias().stream()
        .map(dia -> new Dia(dia, todos, todas).com(marcados))
        .collect(Collectors.toList());
  }

  @Override
  public List<Achado> procurar(String nome) {
    if (nome.isBlank()) return List.of();
    var hoje = relogio.agora().toLocalDate();
    var todas = new Rotinas(rotinas.todas());
    return itens.todos().stream()
        .filter(item -> item.plano().titulo().tem(nome))
        .map(item -> Achado.de(item, hoje, todas))
        .sorted(Achado.EM_ORDEM)
        .collect(Collectors.toList());
  }
}

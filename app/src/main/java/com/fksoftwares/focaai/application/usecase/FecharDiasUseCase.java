package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.FecharDiasPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PlanejadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.PlanejamentoService;
import com.fksoftwares.focaai.domain.historico.Planejado;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.util.ArrayList;
import java.util.List;

public final class FecharDiasUseCase implements FecharDiasPort {
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final PlanejadoRepositoryPort planejados;
  private final RelogioPort relogio;
  private final PlanejamentoService planejamento = new PlanejamentoService();

  public FecharDiasUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      PlanejadoRepositoryPort planejados,
      RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.planejados = planejados;
    this.relogio = relogio;
  }

  @Override
  public void fechar() {
    var ontem = relogio.agora().toLocalDate().minusDays(1);
    var fechado = planejados.fechadoAte();
    if (fechado.isEmpty()) {
      planejados.fechar(ontem, List.of());
      return;
    }
    if (!fechado.get().isBefore(ontem)) return;
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    var faltavam = new ArrayList<Planejado>();
    for (var dia = fechado.get().plusDays(1); !dia.isAfter(ontem); dia = dia.plusDays(1))
      faltavam.addAll(planejamento.doDia(new Dia(dia, todos, todas), todas));
    planejados.fechar(ontem, faltavam);
  }
}

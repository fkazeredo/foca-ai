package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.FecharDiasPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PlanejadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.PlanejamentoService;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
    planejados.fechar(
        ontem,
        Stream.iterate(fechado.get().plusDays(1), dia -> dia.plusDays(1))
            .takeWhile(dia -> !dia.isAfter(ontem))
            .flatMap(dia -> planejamento.doDia(new Dia(dia, todos, todas), todas).stream())
            .collect(Collectors.toList()));
  }
}

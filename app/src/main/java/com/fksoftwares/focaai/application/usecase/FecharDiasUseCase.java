package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.FecharDiasPort;
import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PlanejadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.decisao.ComprasEmEspera;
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
  private final DecisaoRepositoryPort decisoes;
  private final HistoricoRepositoryPort historico;
  private final TransacaoPort transacao;
  private final RelogioPort relogio;
  private final PlanejamentoService planejamento = new PlanejamentoService();

  public FecharDiasUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      PlanejadoRepositoryPort planejados,
      DecisaoRepositoryPort decisoes,
      HistoricoRepositoryPort historico,
      TransacaoPort transacao,
      RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.planejados = planejados;
    this.decisoes = decisoes;
    this.historico = historico;
    this.transacao = transacao;
    this.relogio = relogio;
  }

  @Override
  public void fechar() {
    deixarPassar();
    guardarPlanos();
  }

  /** A compra que ficou sem resposta depois da espera se encerra sozinha. */
  private void deixarPassar() {
    for (var decisao : ComprasEmEspera.de(decisoes.todas()).todas())
      decisao
          .deixarPassar(relogio.agora())
          .ifPresent(
              registro ->
                  transacao.executar(
                      () -> {
                        historico.registrar(registro);
                        decisoes.salvar(decisao);
                      }));
  }

  private void guardarPlanos() {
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

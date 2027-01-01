package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.AgendadorDeAvisosPort;
import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.EstoqueRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Fontes;
import com.fksoftwares.focaai.domain.aviso.ProgramacaoDeAvisosService;
import com.fksoftwares.focaai.domain.estoque.PrevisaoDeEstoqueService;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.time.LocalDateTime;
import java.util.List;

public final class ProgramarAvisosUseCase implements ProgramarAvisosPort {
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final EstoqueRepositoryPort estoques;
  private final SessaoDeFocoRepositoryPort sessoes;
  private final SaidaRepositoryPort saidas;
  private final DecisaoRepositoryPort decisoes;
  private final PreferenciasPort preferencias;
  private final AgendadorDeAvisosPort agendador;
  private final RelogioPort relogio;
  private final PrevisaoDeEstoqueService previsao = new PrevisaoDeEstoqueService();
  private final ProgramacaoDeAvisosService programacao = new ProgramacaoDeAvisosService();

  public ProgramarAvisosUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      EstoqueRepositoryPort estoques,
      SessaoDeFocoRepositoryPort sessoes,
      SaidaRepositoryPort saidas,
      DecisaoRepositoryPort decisoes,
      PreferenciasPort preferencias,
      AgendadorDeAvisosPort agendador,
      RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.estoques = estoques;
    this.sessoes = sessoes;
    this.saidas = saidas;
    this.decisoes = decisoes;
    this.preferencias = preferencias;
    this.agendador = agendador;
    this.relogio = relogio;
  }

  @Override
  public void programar() {
    agendador.reprogramar(previstos(relogio.agora()));
  }

  List<Aviso> previstos(LocalDateTime aPartirDe) {
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    var escolhas = preferencias.ler();
    return programacao.programar(
        Fontes.de(todos, todas)
            .comSessao(sessoes.aberta())
            .comSaida(saidas.aberta())
            .comDecisoes(decisoes.todas())
            .noRitmo(escolhas.ritmo())
            .comEstoques(
                previsao.prever(estoques.todos(), todos, todas, aPartirDe.toLocalDate()),
                escolhas.avisoDeEstoque()),
        aPartirDe);
  }
}

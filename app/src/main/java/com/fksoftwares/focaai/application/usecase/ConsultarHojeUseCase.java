package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarHojePort;
import com.fksoftwares.focaai.application.port.in.DecisaoEmPauta;
import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.domain.decisao.Regras;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ProximaAcaoService;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.util.stream.Collectors;

public final class ConsultarHojeUseCase implements ConsultarHojePort {
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final SessaoDeFocoRepositoryPort sessoes;
  private final SaidaRepositoryPort saidas;
  private final DecisaoRepositoryPort decisoes;
  private final PreferenciasPort preferencias;
  private final RelogioPort relogio;
  private final ProximaAcaoService proximaAcao = new ProximaAcaoService();

  public ConsultarHojeUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      SessaoDeFocoRepositoryPort sessoes,
      SaidaRepositoryPort saidas,
      DecisaoRepositoryPort decisoes,
      PreferenciasPort preferencias,
      RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.sessoes = sessoes;
    this.saidas = saidas;
    this.decisoes = decisoes;
    this.preferencias = preferencias;
    this.relogio = relogio;
  }

  @Override
  public Hoje consultar() {
    var agora = relogio.agora();
    var data = Virada.dia(agora);
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    var dia = new Dia(data, todos, todas);
    return new Hoje(
        agora,
        dia,
        new Dia(data.plusDays(1), todos, todas),
        proximaAcao.escolher(dia, agora),
        sessoes.aberta(),
        saidas.aberta().isPresent(),
        DecisaoEmPauta.primeira(decisoes.todas(), new Regras(decisoes.regras()), agora),
        preferencias.ler().essencial(),
        todos.stream().filter(item -> item.atrasado(data)).collect(Collectors.toList()),
        todas.desligadasEm(data));
  }
}

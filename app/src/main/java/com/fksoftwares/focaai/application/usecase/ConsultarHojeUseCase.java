package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConferirSobreposicoesPort;
import com.fksoftwares.focaai.application.port.in.ConsultarHojePort;
import com.fksoftwares.focaai.application.port.in.DecisaoEmPauta;
import com.fksoftwares.focaai.application.port.in.GerenciarRegrasPort;
import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RemedioEmFaltaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ProximaAcaoService;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.util.stream.Collectors;

public final class ConsultarHojeUseCase implements ConsultarHojePort {
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final FeriadoRepositoryPort feriados;
  private final SessaoDeFocoRepositoryPort sessoes;
  private final SaidaRepositoryPort saidas;
  private final DecisaoRepositoryPort decisoes;
  private final GerenciarRegrasPort regras;
  private final RemedioEmFaltaRepositoryPort faltas;
  private final ConferirSobreposicoesPort sobreposicoes;
  private final Combinados combinados;
  private final PreferenciasPort preferencias;
  private final RelogioPort relogio;
  private final ProximaAcaoService proximaAcao = new ProximaAcaoService();

  public ConsultarHojeUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      FeriadoRepositoryPort feriados,
      SessaoDeFocoRepositoryPort sessoes,
      SaidaRepositoryPort saidas,
      DecisaoRepositoryPort decisoes,
      RegraRepositoryPort combinadas,
      TextosPort textos,
      GerenciarRegrasPort regras,
      RemedioEmFaltaRepositoryPort faltas,
      ConferirSobreposicoesPort sobreposicoes,
      PreferenciasPort preferencias,
      RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.feriados = feriados;
    this.sessoes = sessoes;
    this.saidas = saidas;
    this.decisoes = decisoes;
    this.regras = regras;
    this.faltas = faltas;
    this.sobreposicoes = sobreposicoes;
    this.combinados = new Combinados(combinadas, relogio, textos);
    this.preferencias = preferencias;
    this.relogio = relogio;
  }

  @Override
  public Hoje consultar() {
    var agora = relogio.agora();
    var data = agora.toLocalDate();
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    var escolhas = preferencias.ler();
    var dia =
        Dia.deAgora(agora, todos, todas, escolhas.ritmo().manha())
            .com(feriados.todos());
    return new Hoje(
        agora,
        dia,
        new Dia(data.plusDays(1), todos, todas),
        proximaAcao.escolher(dia, agora),
        sessoes.aberta(),
        saidas.aberta().isPresent(),
        DecisaoEmPauta.primeira(decisoes.todas(), combinados.regras(), agora),
        escolhas.poucaEnergia(data),
        regras.sugestao(),
        todos.stream()
            .filter(item -> item.atrasado(data) && !dia.tem(item))
            .collect(Collectors.toList()),
        todas.desligadasEm(data),
        faltas.todos(),
        sobreposicoes.proximas());
  }
}

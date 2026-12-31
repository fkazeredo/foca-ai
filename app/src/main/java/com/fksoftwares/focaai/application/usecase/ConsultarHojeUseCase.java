package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarHojePort;
import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.application.port.out.CompromissoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.DesejoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ProximaAcaoService;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class ConsultarHojeUseCase implements ConsultarHojePort {
  private final TarefaRepositoryPort tarefas;
  private final RotinaRepositoryPort rotinas;
  private final CompromissoRepositoryPort compromissos;
  private final SessaoDeFocoRepositoryPort sessoes;
  private final SaidaRepositoryPort saidas;
  private final DesejoRepositoryPort desejos;
  private final PreferenciasPort preferencias;
  private final RelogioPort relogio;
  private final ProximaAcaoService proximaAcao = new ProximaAcaoService();

  public ConsultarHojeUseCase(
      TarefaRepositoryPort tarefas,
      RotinaRepositoryPort rotinas,
      CompromissoRepositoryPort compromissos,
      SessaoDeFocoRepositoryPort sessoes,
      SaidaRepositoryPort saidas,
      DesejoRepositoryPort desejos,
      PreferenciasPort preferencias,
      RelogioPort relogio) {
    this.tarefas = tarefas;
    this.rotinas = rotinas;
    this.compromissos = compromissos;
    this.sessoes = sessoes;
    this.saidas = saidas;
    this.desejos = desejos;
    this.preferencias = preferencias;
    this.relogio = relogio;
  }

  @Override
  public Hoje consultar() {
    var agora = relogio.agora();
    var data = agora.toLocalDate();
    var todas = tarefas.todas();
    var dia = new Dia(data, todas, rotinas.todas(), compromissos.todos());
    return new Hoje(
        agora,
        dia,
        proximaAcao.escolher(dia, agora),
        sessoes.aberta(),
        saidas.aberta().isPresent(),
        preferencias.ler().essencial(),
        filtrar(todas, tarefa -> tarefa.aberta() && tarefa.plano().dia().isEmpty()),
        filtrar(todas, tarefa -> tarefa.atrasada(data)),
        desejos.todos().stream()
            .filter(desejo -> desejo.prontoParaRever(agora))
            .collect(Collectors.toList()));
  }

  private List<Tarefa> filtrar(List<Tarefa> todas, Predicate<Tarefa> criterio) {
    return todas.stream().filter(criterio).collect(Collectors.toList());
  }
}

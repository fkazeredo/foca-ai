package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.AgendadorDeAvisosPort;
import com.fksoftwares.focaai.application.port.out.AlarmeRepositoryPort;
import com.fksoftwares.focaai.application.port.out.CompromissoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.DesejoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Fontes;
import com.fksoftwares.focaai.domain.aviso.ProgramacaoDeAvisosService;
import java.time.LocalDateTime;
import java.util.List;

public final class ProgramarAvisosUseCase implements ProgramarAvisosPort {
  private final TarefaRepositoryPort tarefas;
  private final RotinaRepositoryPort rotinas;
  private final CompromissoRepositoryPort compromissos;
  private final AlarmeRepositoryPort alarmes;
  private final DesejoRepositoryPort desejos;
  private final SessaoDeFocoRepositoryPort sessoes;
  private final SaidaRepositoryPort saidas;
  private final PreferenciasPort preferencias;
  private final AgendadorDeAvisosPort agendador;
  private final RelogioPort relogio;
  private final ProgramacaoDeAvisosService programacao = new ProgramacaoDeAvisosService();

  public ProgramarAvisosUseCase(
      TarefaRepositoryPort tarefas,
      RotinaRepositoryPort rotinas,
      CompromissoRepositoryPort compromissos,
      AlarmeRepositoryPort alarmes,
      DesejoRepositoryPort desejos,
      SessaoDeFocoRepositoryPort sessoes,
      SaidaRepositoryPort saidas,
      PreferenciasPort preferencias,
      AgendadorDeAvisosPort agendador,
      RelogioPort relogio) {
    this.tarefas = tarefas;
    this.rotinas = rotinas;
    this.compromissos = compromissos;
    this.alarmes = alarmes;
    this.desejos = desejos;
    this.sessoes = sessoes;
    this.saidas = saidas;
    this.preferencias = preferencias;
    this.agendador = agendador;
    this.relogio = relogio;
  }

  @Override
  public void programar() {
    agendador.reprogramar(previstos(relogio.agora()));
  }

  List<Aviso> previstos(LocalDateTime aPartirDe) {
    var fontes =
        Fontes.vazias()
            .comTarefas(tarefas.todas())
            .comRotinas(rotinas.todas())
            .comCompromissos(compromissos.todos())
            .comAlarmes(alarmes.todos())
            .comDesejos(desejos.todos())
            .comSessao(sessoes.aberta().orElse(null))
            .comSaida(saidas.aberta().orElse(null))
            .comDicas(preferencias.ler().dicas());
    return programacao.programar(fontes, aPartirDe);
  }
}

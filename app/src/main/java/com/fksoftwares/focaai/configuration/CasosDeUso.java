package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.in.*;
import com.fksoftwares.focaai.application.usecase.*;

/** Monta os casos de uso. Quem usa enxerga somente as portas de entrada. */
public final class CasosDeUso {
  public final ConsultarHojePort hoje;
  public final GerenciarTarefasPort tarefas;
  public final GerenciarRotinasPort rotinas;
  public final GerenciarAgendaPort agenda;
  public final GerenciarAlarmesPort alarmes;
  public final GerenciarComprasPort compras;
  public final DecidirComprasPort desejos;
  public final ConduzirFocoPort foco;
  public final ConduzirSaidaPort saidas;
  public final ReplanejarDiaPort replanejar;
  public final ConsultarHistoricoPort historico;
  public final RegistrarDiarioPort diario;
  public final AjustarPreferenciasPort preferencias;
  public final GuardarCopiaPort copia;
  public final ProgramarAvisosPort programarAvisos;
  public final ResponderAvisosPort responderAvisos;

  public CasosDeUso(Portas p) {
    var programacao =
        new ProgramarAvisosUseCase(
            p.tarefas,
            p.rotinas,
            p.compromissos,
            p.alarmes,
            p.desejos,
            p.sessoes,
            p.saidas,
            p.preferencias,
            p.agendador,
            p.relogio);
    var sequencia = new SequenciaDeRotinas(p.rotinas);
    programarAvisos = programacao;
    tarefas =
        new GerenciarTarefasUseCase(
            p.tarefas, p.historico, sequencia, p.relogio, p.transacao, programacao);
    rotinas =
        new GerenciarRotinasUseCase(
            p.rotinas, p.historico, sequencia, p.relogio, p.transacao, programacao);
    agenda = new GerenciarAgendaUseCase(p.compromissos, p.tarefas, p.rotinas, programacao);
    alarmes = new GerenciarAlarmesUseCase(p.alarmes, p.relogio, programacao);
    compras = new GerenciarComprasUseCase(p.compras);
    desejos =
        new DecidirComprasUseCase(p.desejos, p.historico, p.relogio, p.transacao, programacao);
    foco =
        new ConduzirFocoUseCase(
            p.sessoes,
            p.distracoes,
            p.tarefas,
            p.rotinas,
            p.historico,
            p.preferencias,
            p.notificador,
            p.relogio,
            p.transacao,
            programacao);
    saidas = new ConduzirSaidaUseCase(p.saidas, p.historico, p.relogio, p.transacao, programacao);
    hoje =
        new ConsultarHojeUseCase(
            p.tarefas,
            p.rotinas,
            p.compromissos,
            p.sessoes,
            p.saidas,
            p.desejos,
            p.preferencias,
            p.relogio);
    replanejar = new ReplanejarDiaUseCase(tarefas, p.compromissos, p.relogio);
    historico = new ConsultarHistoricoUseCase(p.historico, p.tarefas, p.arquivo);
    diario = new RegistrarDiarioUseCase(p.diario, p.arquivo, p.relogio);
    preferencias = new AjustarPreferenciasUseCase(p.preferencias, programacao);
    copia = new GuardarCopiaUseCase(p.arquivo, programacao);
    responderAvisos =
        new ResponderAvisosUseCase(
            programacao,
            tarefas,
            rotinas,
            p.alarmes,
            p.historico,
            p.preferencias,
            p.agendador,
            p.notificador,
            p.relogio);
  }
}

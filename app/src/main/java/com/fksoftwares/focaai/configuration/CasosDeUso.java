package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.in.*;
import com.fksoftwares.focaai.application.usecase.*;
import com.fksoftwares.focaai.domain.item.Vocabulario;

/** Monta os casos de uso. Quem usa enxerga somente as portas de entrada. */
public final class CasosDeUso {
  public final ConsultarHojePort hoje;
  public final ConsultarAgendaPort agenda;
  public final GerenciarItensPort itens;
  public final ConsultarGuardadosPort guardados;
  public final GerenciarRotinasPort rotinas;
  public final PersonalizarDiaPort dia;
  public final ComprarRemedioPort remedios;
  public final ConferirSobreposicoesPort sobreposicoes;
  public final FecharDiasPort dias;
  public final DecidirComCalmaPort decisoes;
  public final AntesDeAgirPort antesDeAgir;
  public final GerenciarRegrasPort regras;
  public final ConsultarAjudaPort ajuda;
  public final ConduzirFocoPort foco;
  public final ConduzirSaidaPort saidas;
  public final ReplanejarDiaPort replanejar;
  public final ConsultarHistoricoPort historico;
  public final ConsultarRelatorioPort relatorio;
  public final RegistrarDiarioPort diario;
  public final AjustarPreferenciasPort preferencias;
  public final GuardarCopiaPort copia;
  public final ProgramarAvisosPort programarAvisos;
  public final SilenciarAvisosPort silencio;
  public final ResponderAvisosPort responderAvisos;

  /** O que o app reconhece enquanto a pessoa escreve. */
  public final Vocabulario vocabulario;

  public CasosDeUso(Portas p) {
    vocabulario = p.vocabulario;
    var programacao =
        new ProgramarAvisosUseCase(
            p.itens,
            p.rotinas,
            p.faltas,
            p.sobreposicoes,
            p.sessoes,
            p.saidas,
            p.decisoes,
            p.preferencias,
            p.agendador,
            p.relogio);
    programarAvisos = programacao;
    itens =
        new GerenciarItensUseCase(
            p.itens, p.rotinas, p.historico, p.relogio, p.transacao, programacao, p.textos,
            p.preferencias, p.notificador);
    rotinas =
        new GerenciarRotinasUseCase(
            p.rotinas, p.itens, p.historico, p.relogio, p.transacao, programacao);
    dia =
        new PersonalizarDiaUseCase(
            p.feriados,
            p.rotinas,
            p.itens,
            p.historico,
            p.relogio,
            p.transacao,
            programacao);
    remedios =
        new ComprarRemedioUseCase(
            p.faltas, p.itens, p.historico, p.relogio, p.transacao, programacao, p.textos);
    sobreposicoes =
        new ConferirSobreposicoesUseCase(
            p.itens, p.rotinas, p.sobreposicoes, programacao, p.relogio);
    dias = 
        new FecharDiasUseCase(
            p.itens,
            p.rotinas,
            p.planejados,
            p.decisoes,
            p.historico,
            p.transacao,
            p.relogio);
    agenda = new ConsultarAgendaUseCase(p.itens, p.rotinas, p.feriados, p.relogio);
    guardados = 
        new ConsultarGuardadosUseCase(p.itens, p.distracoes, p.decisoes, p.relogio);
    regras = new GerenciarRegrasUseCase(p.regras, p.textos, p.decisoes, p.relogio);
    antesDeAgir = new AntesDeAgirUseCase(p.regras, p.textos, itens, p.relogio);
    decisoes =
        new DecidirComCalmaUseCase(
            p.decisoes, p.regras, p.textos, p.saidas, p.historico, p.relogio, p.transacao, programacao);
    foco =
        new ConduzirFocoUseCase(
            p.sessoes,
            p.distracoes,
            p.itens,
            p.historico,
            p.notificador,
            p.relogio,
            p.transacao,
            programacao);
    saidas = new ConduzirSaidaUseCase(p.saidas, p.historico, p.relogio, p.transacao, programacao);
    hoje =
        new ConsultarHojeUseCase(
            p.itens,
            p.rotinas,
            p.feriados,
            p.sessoes,
            p.saidas,
            p.decisoes,
            p.regras,
            p.textos,
            regras,
            p.faltas,
            sobreposicoes,
            p.preferencias,
            p.relogio);
    replanejar = new ReplanejarDiaUseCase(itens, p.rotinas, p.relogio);
    ajuda = new ConsultarAjudaUseCase(hoje, replanejar, p.vocabulario);
    historico = new ConsultarHistoricoUseCase(
            p.historico, p.itens, p.feriados, p.relogio, p.arquivo, p.textos);
    relatorio =
        new ConsultarRelatorioUseCase(
            dias,
            p.planejados,
            p.historico,
            p.itens,
            p.rotinas,
            p.diario,
            p.regras,
            p.decisoes,
            p.arquivo,
            p.textos,
            p.relogio);
    diario = new RegistrarDiarioUseCase(p.diario, p.arquivo, p.relogio, p.textos);
    preferencias = new AjustarPreferenciasUseCase(p.preferencias, programacao);
    copia = new GuardarCopiaUseCase(p.arquivo, programacao, p.preferencias, p.relogio);
    silencio = new SilenciarAvisosUseCase(p.preferencias, programacao, p.notificador, p.relogio);
    responderAvisos =
        new ResponderAvisosUseCase(
            programacao, itens, antesDeAgir, p.rotinas, p.preferencias, p.notificador, p.relogio, p.vocabulario);
  }
}

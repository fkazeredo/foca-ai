package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarRotinasPort;
import com.fksoftwares.focaai.application.port.in.GerenciarTarefasPort;
import com.fksoftwares.focaai.application.port.in.ResponderAvisosPort;
import com.fksoftwares.focaai.application.port.out.AgendadorDeAvisosPort;
import com.fksoftwares.focaai.application.port.out.AlarmeRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;

public final class ResponderAvisosUseCase implements ResponderAvisosPort {
  private static final int MINUTOS_DE_SONECA = 10;
  private final ProgramarAvisosUseCase programacao;
  private final GerenciarTarefasPort tarefas;
  private final GerenciarRotinasPort rotinas;
  private final AlarmeRepositoryPort alarmes;
  private final HistoricoRepositoryPort historico;
  private final PreferenciasPort preferencias;
  private final AgendadorDeAvisosPort agendador;
  private final NotificadorPort notificador;
  private final RelogioPort relogio;

  public ResponderAvisosUseCase(
      ProgramarAvisosUseCase programacao,
      GerenciarTarefasPort tarefas,
      GerenciarRotinasPort rotinas,
      AlarmeRepositoryPort alarmes,
      HistoricoRepositoryPort historico,
      PreferenciasPort preferencias,
      AgendadorDeAvisosPort agendador,
      NotificadorPort notificador,
      RelogioPort relogio) {
    this.programacao = programacao;
    this.tarefas = tarefas;
    this.rotinas = rotinas;
    this.alarmes = alarmes;
    this.historico = historico;
    this.preferencias = preferencias;
    this.agendador = agendador;
    this.notificador = notificador;
    this.relogio = relogio;
  }

  @Override
  public void entregar(Aviso aviso) {
    if (aindaPrevisto(aviso)) mostrar(aviso);
    programacao.programar();
  }

  /** Refaz a conta no instante do aviso: se o plano mudou, ele não aparece mais. */
  private boolean aindaPrevisto(Aviso aviso) {
    return programacao.previstos(aviso.quando().minusSeconds(1)).stream()
        .anyMatch(previsto -> previsto.chave().equals(aviso.chave()));
  }

  @Override
  public void entregarSoneca(Aviso aviso) {
    if (aberto(aviso)) mostrar(aviso);
  }

  @Override
  public void adiar(Aviso aviso) {
    notificador.retirar(aviso);
    var agora = relogio.agora();
    if (aviso.tipo() == TipoDeAviso.ALARME) {
      aviso
          .origem()
          .flatMap(alarmes::buscar)
          .ifPresent(
              alarme -> {
                historico.registrar(alarme.adiar(agora, MINUTOS_DE_SONECA));
                alarmes.salvar(alarme);
              });
      programacao.programar();
      return;
    }
    var registro = Registro.de(TipoDeRegistro.ADIAMENTO, aviso.titulo(), agora);
    historico.registrar(aviso.origem().map(registro::sobre).orElse(registro));
    agendador.adiar(
        new Aviso(
            aviso.tipo(),
            aviso.origem().orElse(null),
            aviso.titulo(),
            agora.plusMinutes(MINUTOS_DE_SONECA),
            aviso.intensidade()));
  }

  @Override
  public void dispensar(Aviso aviso) {
    notificador.retirar(aviso);
    if (aviso.tipo() != TipoDeAviso.ALARME) return;
    aviso
        .origem()
        .flatMap(alarmes::buscar)
        .ifPresent(
            alarme -> {
              historico.registrar(alarme.dispensar(relogio.agora()));
              alarmes.salvar(alarme);
            });
    programacao.programar();
  }

  @Override
  public void concluir(Aviso aviso) {
    notificador.retirar(aviso);
    if (!aberto(aviso)) return;
    if (aviso.tipo() == TipoDeAviso.TAREFA) tarefas.concluir(aviso.origem().orElseThrow());
    if (aviso.tipo() == TipoDeAviso.ROTINA)
      rotinas.concluir(aviso.origem().orElseThrow(), aviso.quando().toLocalDate());
  }

  private boolean aberto(Aviso aviso) {
    if (aviso.tipo() == TipoDeAviso.TAREFA)
      return aviso.origem().flatMap(tarefas::buscar).filter(Tarefa::aberta).isPresent();
    if (aviso.tipo() == TipoDeAviso.ROTINA)
      return aviso
          .origem()
          .flatMap(rotinas::buscar)
          .filter(rotina -> rotina.pendente(aviso.quando().toLocalDate()))
          .isPresent();
    return true;
  }

  private void mostrar(Aviso aviso) {
    notificador.mostrar(aviso, Mensagem.de(aviso, preferencias.ler().titulosNosAvisos()));
  }
}

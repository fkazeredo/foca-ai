package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarTarefasPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class GerenciarTarefasUseCase implements GerenciarTarefasPort {
  private final TarefaRepositoryPort tarefas;
  private final HistoricoRepositoryPort historico;
  private final SequenciaDeRotinas sequencia;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public GerenciarTarefasUseCase(
      TarefaRepositoryPort tarefas,
      HistoricoRepositoryPort historico,
      SequenciaDeRotinas sequencia,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.tarefas = tarefas;
    this.historico = historico;
    this.sequencia = sequencia;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public List<Tarefa> listar() {
    return tarefas.todas();
  }

  @Override
  public Optional<Tarefa> buscar(Id id) {
    return tarefas.buscar(id);
  }

  @Override
  public Id salvar(Id id, PlanoDeTarefa plano) {
    var tarefa = id == null ? Tarefa.nova(plano) : exigir(id);
    if (id != null) tarefa.revisar(plano);
    tarefas.salvar(tarefa);
    avisos.programar();
    return tarefa.id();
  }

  @Override
  public void concluir(Id id) {
    transacao.executar(
        () -> {
          var tarefa = exigir(id);
          historico.registrar(tarefa.concluir(relogio.agora()));
          tarefas.salvar(tarefa);
          sequencia.liberar(id, relogio.agora());
        });
    avisos.programar();
  }

  @Override
  public void reabrir(Id id) {
    transacao.executar(
        () -> {
          var tarefa = exigir(id);
          tarefa.reabrir();
          tarefas.salvar(tarefa);
          historico.sobre(id).stream()
              .filter(registro -> registro.tipo() == TipoDeRegistro.TAREFA_CONCLUIDA)
              .forEach(registro -> historico.excluir(registro.id()));
        });
    avisos.programar();
  }

  @Override
  public void excluir(Id id) {
    tarefas.excluir(id);
    avisos.programar();
  }

  @Override
  public void reagendar(Id id, LocalDate dia) {
    alterar(id, tarefa -> tarefa.reagendar(dia));
    avisos.programar();
  }

  @Override
  public void alternarEtapa(Id id, int indice) {
    alterar(id, tarefa -> tarefa.alternarEtapa(indice));
  }

  @Override
  public void comecarPor(Id id, String passo) {
    alterar(id, tarefa -> tarefa.comecarPor(passo));
  }

  @Override
  public void guardarPista(Id id, String pista) {
    alterar(id, tarefa -> tarefa.guardarPista(pista));
  }

  @Override
  public void fixar(Id id, boolean fixada) {
    transacao.executar(
        () -> {
          tarefas.todas().stream().filter(Tarefa::fixada).forEach(this::soltar);
          if (fixada) alterar(id, Tarefa::fixar);
        });
  }

  @Override
  public void ajustarEstimativa(Id id, int minutos) {
    alterar(id, tarefa -> tarefa.ajustarEstimativa(minutos));
  }

  private void soltar(Tarefa tarefa) {
    tarefa.soltar();
    tarefas.salvar(tarefa);
  }

  private void alterar(Id id, Consumer<Tarefa> mudanca) {
    var tarefa = exigir(id);
    mudanca.accept(tarefa);
    tarefas.salvar(tarefa);
  }

  private Tarefa exigir(Id id) {
    return tarefas.buscar(id).orElseThrow(() -> new RegraVioladaException("Essa tarefa não existe mais"));
  }
}

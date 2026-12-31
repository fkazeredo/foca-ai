package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarAgendaPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.CompromissoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.agenda.PlanoDeCompromisso;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class GerenciarAgendaUseCase implements GerenciarAgendaPort {
  private final CompromissoRepositoryPort compromissos;
  private final TarefaRepositoryPort tarefas;
  private final RotinaRepositoryPort rotinas;
  private final ProgramarAvisosPort avisos;

  public GerenciarAgendaUseCase(
      CompromissoRepositoryPort compromissos,
      TarefaRepositoryPort tarefas,
      RotinaRepositoryPort rotinas,
      ProgramarAvisosPort avisos) {
    this.compromissos = compromissos;
    this.tarefas = tarefas;
    this.rotinas = rotinas;
    this.avisos = avisos;
  }

  @Override
  public List<Dia> consultar(Periodo periodo) {
    var todasAsTarefas = tarefas.todas();
    var todasAsRotinas = rotinas.todas();
    var todosOsCompromissos = compromissos.todos();
    return periodo.dias().stream()
        .map(dia -> new Dia(dia, todasAsTarefas, todasAsRotinas, todosOsCompromissos))
        .collect(Collectors.toList());
  }

  @Override
  public Optional<Compromisso> buscar(Id id) {
    return compromissos.buscar(id);
  }

  @Override
  public Id salvar(Id id, PlanoDeCompromisso plano) {
    var compromisso = id == null ? Compromisso.novo(plano) : exigir(id);
    if (id != null) compromisso.revisar(plano);
    compromissos.salvar(compromisso);
    avisos.programar();
    return compromisso.id();
  }

  @Override
  public void cancelarEm(Id id, LocalDate dia) {
    var compromisso = exigir(id);
    compromisso.cancelarEm(dia);
    compromissos.salvar(compromisso);
    avisos.programar();
  }

  @Override
  public void excluir(Id id) {
    compromissos.excluir(id);
    avisos.programar();
  }

  private Compromisso exigir(Id id) {
    return compromissos
        .buscar(id)
        .orElseThrow(() -> new RegraVioladaException("Esse compromisso não existe mais"));
  }
}

package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarTarefasPort;
import com.fksoftwares.focaai.application.port.in.Replanejamento;
import com.fksoftwares.focaai.application.port.in.ReplanejarDiaPort;
import com.fksoftwares.focaai.application.port.out.CompromissoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ReplanejamentoService;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;

public final class ReplanejarDiaUseCase implements ReplanejarDiaPort {
  private final GerenciarTarefasPort tarefas;
  private final CompromissoRepositoryPort compromissos;
  private final RelogioPort relogio;
  private final ReplanejamentoService replanejamento = new ReplanejamentoService();

  public ReplanejarDiaUseCase(
      GerenciarTarefasPort tarefas, CompromissoRepositoryPort compromissos, RelogioPort relogio) {
    this.tarefas = tarefas;
    this.compromissos = compromissos;
    this.relogio = relogio;
  }

  @Override
  public Replanejamento avaliar() {
    var agora = relogio.agora();
    var hoje = agora.toLocalDate();
    var livres =
        new Dia(hoje, List.of(), List.of(), compromissos.todos()).minutosLivres(agora);
    return new Replanejamento(livres, replanejamento.avaliar(tarefas.listar(), livres, hoje));
  }

  @Override
  public void mover(Id tarefa, LocalDate dia) {
    tarefas.reagendar(tarefa, dia);
  }
}

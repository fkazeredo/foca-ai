package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarHistoricoPort;
import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.domain.historico.Panorama;
import com.fksoftwares.focaai.domain.historico.PercepcaoDeTempoService;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.SugestaoDeEstimativa;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class ConsultarHistoricoUseCase implements ConsultarHistoricoPort {
  private final HistoricoRepositoryPort historico;
  private final TarefaRepositoryPort tarefas;
  private final ArquivoPort arquivo;
  private final PercepcaoDeTempoService percepcao = new PercepcaoDeTempoService();
  private final RelatorioDoHistorico relatorio = new RelatorioDoHistorico();

  public ConsultarHistoricoUseCase(
      HistoricoRepositoryPort historico, TarefaRepositoryPort tarefas, ArquivoPort arquivo) {
    this.historico = historico;
    this.tarefas = tarefas;
    this.arquivo = arquivo;
  }

  @Override
  public Panorama consultar(Periodo periodo) {
    return Panorama.de(periodo, historico.de(periodo));
  }

  @Override
  public List<SugestaoDeEstimativa> sugestoesDeEstimativa() {
    return tarefas.todas().stream()
        .filter(Tarefa::aberta)
        .map(
            tarefa ->
                percepcao.comparar(
                    tarefa.id(),
                    tarefa.titulo(),
                    tarefa.plano().minutosEstimados(),
                    historico.sobre(tarefa.id())))
        .flatMap(Optional::stream)
        .collect(Collectors.toList());
  }

  @Override
  public void excluir(Id registro) {
    historico.excluir(registro);
  }

  @Override
  public void exportarPdf(Periodo periodo, String destino) {
    arquivo.gravarPdf(destino, relatorio.texto(consultar(periodo)));
  }

  @Override
  public void exportarCsv(Periodo periodo, String destino) {
    arquivo.gravarTexto(destino, relatorio.csv(consultar(periodo)));
  }
}

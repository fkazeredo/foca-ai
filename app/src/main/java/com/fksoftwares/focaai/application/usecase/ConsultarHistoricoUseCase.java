package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarHistoricoPort;
import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.historico.Panorama;
import com.fksoftwares.focaai.domain.historico.PercepcaoDeTempoService;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.SugestaoDeEstimativa;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class ConsultarHistoricoUseCase implements ConsultarHistoricoPort {
  private final HistoricoRepositoryPort historico;
  private final ItemRepositoryPort itens;
  private final ArquivoPort arquivo;
  private final PercepcaoDeTempoService percepcao = new PercepcaoDeTempoService();
  private final RelatorioDoHistorico relatorio;

  public ConsultarHistoricoUseCase(
      HistoricoRepositoryPort historico, ItemRepositoryPort itens,
      ArquivoPort arquivo,
      TextosPort textos) {
    this.historico = historico;
    this.itens = itens;
    this.arquivo = arquivo;
    this.relatorio = new RelatorioDoHistorico(textos);
  }

  @Override
  public Panorama consultar(Periodo periodo) {
    return Panorama.de(periodo, historico.de(periodo));
  }

  @Override
  public List<SugestaoDeEstimativa> sugestoesDeEstimativa() {
    return itens.todos().stream()
        .filter(item -> item.tipo().aceitaFoco())
        .map(
            item ->
                percepcao.comparar(
                    item.id(),
                    item.titulo(),
                    item.plano().detalhes().minutos(),
                    historico.sobre(item.id())))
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

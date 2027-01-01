package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.relatorio.Documento;
import com.fksoftwares.focaai.domain.relatorio.Secao;
import java.util.Set;
import java.util.function.Consumer;

public final class RelatorioViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;

  RelatorioViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public void montar(Periodo periodo, Set<Secao> secoes, Consumer<Documento> destino) {
    ambiente.ler(
        () -> {
          casos.dias.fechar();
          return casos.relatorio.montar(periodo, secoes);
        },
        documento -> ambiente.naTela(() -> destino.accept(documento)));
  }

  public void exportar(Periodo periodo, Set<Secao> secoes, String destino, boolean pdf) {
    ambiente.fazer(
        () -> {
          if (pdf) casos.relatorio.exportarPdf(periodo, secoes, destino);
          else casos.relatorio.exportarPlanilha(periodo, secoes, destino);
        },
        () -> ambiente.avisar(R.string.arquivo_salvo));
  }
}

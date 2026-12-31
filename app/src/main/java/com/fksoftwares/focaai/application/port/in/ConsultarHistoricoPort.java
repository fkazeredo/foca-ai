package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.historico.Panorama;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.SugestaoDeEstimativa;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;

public interface ConsultarHistoricoPort {
  Panorama consultar(Periodo periodo);

  List<SugestaoDeEstimativa> sugestoesDeEstimativa();

  void excluir(Id registro);

  void exportarPdf(Periodo periodo, String destino);

  void exportarCsv(Periodo periodo, String destino);
}

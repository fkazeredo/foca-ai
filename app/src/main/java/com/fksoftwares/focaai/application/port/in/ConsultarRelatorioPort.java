package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.relatorio.Documento;
import com.fksoftwares.focaai.domain.relatorio.Secao;
import java.util.Set;

/** O que aconteceu em um período, pronto para ler na tela ou levar para alguém. */
public interface ConsultarRelatorioPort {
  Documento montar(Periodo periodo, Set<Secao> secoes);

  void exportarPdf(Periodo periodo, Set<Secao> secoes, String destino);

  /** Uma linha por item de cada dia. O que é reservado só entra se a seção foi marcada. */
  void exportarPlanilha(Periodo periodo, Set<Secao> secoes, String destino);
}

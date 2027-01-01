package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.historico.Periodo;
import java.util.List;

/** O que bate na mesma hora ou fica perto demais, para a pessoa resolver. */
public interface ConferirSobreposicoesPort {
  /** De agora até o fim dos próximos dias. O que se repete aparece uma vez só. */
  List<Sobreposicao> proximas();

  List<Sobreposicao> em(Periodo periodo);

  /** Está certo assim: não avisa mais deste par nestas horas. */
  void aceitar(Sobreposicao sobreposicao);
}

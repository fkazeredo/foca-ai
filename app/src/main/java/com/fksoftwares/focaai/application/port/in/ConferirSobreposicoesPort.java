package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Conflito;
import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;

/** O que bate na mesma hora ou fica perto demais, para a pessoa resolver. */
public interface ConferirSobreposicoesPort {
  /** De agora até o fim dos próximos dias. O que se repete aparece uma vez só. */
  List<Sobreposicao> proximas();

  List<Sobreposicao> em(Periodo periodo);

  /** Está certo assim: não avisa mais deste par nestas horas. */
  void aceitar(Sobreposicao sobreposicao);

  /**
   * Resolve o conflito e, quando os itens tocarem na mesma hora, manda um aviso só com todos.
   * Devolve como desfazer.
   */
  Runnable juntarAvisos(Conflito conflito);

  /** Com quem este item avisa junto. */
  List<Item> avisamJuntoCom(Id item);

  /** Cada um volta a avisar sozinho. O conflito continua resolvido. */
  void separarAvisos(Id item);
}

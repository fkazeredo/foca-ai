package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import java.util.List;

public final class EstadoDoFoco {
  /** Nulo quando não há sessão aberta. */
  public final SessaoDeFoco sessao;

  public final List<Distracao> distracoes;

  /** O item em que a pessoa está trabalhando, se houver. */
  public final ItemDoDia item;

  /** O próximo compromisso ou marco do dia, se houver. */
  public final ItemDoDia proximo;

  EstadoDoFoco(
      SessaoDeFoco sessao,
      List<Distracao> distracoes,
      ItemDoDia item,
      ItemDoDia proximo) {
    this.sessao = sessao;
    this.distracoes = distracoes;
    this.item = item;
    this.proximo = proximo;
  }
}

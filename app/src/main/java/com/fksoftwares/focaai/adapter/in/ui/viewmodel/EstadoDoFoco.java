package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import java.time.LocalDateTime;
import java.util.List;

public final class EstadoDoFoco {
  /** Nulo quando não há sessão aberta. */
  public final SessaoDeFoco sessao;

  public final MetodoDeFoco metodoPreferido;
  public final List<Distracao> distracoes;

  /** O passo em que a pessoa está, se houver. */
  public final String passo;

  /** Início do próximo compromisso, se houver. */
  public final LocalDateTime proximoCompromisso;

  public final String nomeDoProximo;

  EstadoDoFoco(
      SessaoDeFoco sessao,
      MetodoDeFoco metodoPreferido,
      List<Distracao> distracoes,
      String passo,
      LocalDateTime proximoCompromisso,
      String nomeDoProximo) {
    this.sessao = sessao;
    this.metodoPreferido = metodoPreferido;
    this.distracoes = distracoes;
    this.passo = passo;
    this.proximoCompromisso = proximoCompromisso;
    this.nomeDoProximo = nomeDoProximo;
  }
}

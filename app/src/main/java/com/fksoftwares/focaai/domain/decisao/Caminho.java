package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.regra.Momento;
import java.util.List;

/** Situação que pede uma pausa, com as perguntas que ajudam a enxergar melhor. */
public enum Caminho {
  COMPRAR(
      true,
      Pergunta.COMO_ESTOU,
      Pergunta.DESDE_QUANDO,
      Pergunta.JA_TENHO,
      Pergunta.SE_ESPERAR,
      Pergunta.DE_ONDE_SAI,
      Pergunta.VENDO_A_FATURA),
  GASTAR_MAIS(
      true,
      Pergunta.COMO_ESTOU,
      Pergunta.DINHEIRO_DA_VOLTA,
      Pergunta.JA_PASSOU_HOJE,
      Pergunta.SE_PARAR,
      Pergunta.DE_ONDE_SAI,
      Pergunta.AMANHA_CEDO),
  RESPONDER(
      false,
      Pergunta.COMO_ESTOU,
      Pergunta.PRECISA_AGORA,
      Pergunta.O_QUE_QUER,
      Pergunta.OUTROS_LENDO,
      Pergunta.RELENDO_AMANHA),
  DESISTIR(
      false,
      Pergunta.COMO_ESTOU,
      Pergunta.O_QUE_MUDOU,
      Pergunta.COMO_DECIDIU,
      Pergunta.TEM_VOLTA,
      Pergunta.SE_MANTIVER,
      Pergunta.DAQUI_A_UMA_SEMANA);

  private final boolean envolveDinheiro;
  private final List<Pergunta> perguntas;

  Caminho(boolean envolveDinheiro, Pergunta... perguntas) {
    this.envolveDinheiro = envolveDinheiro;
    this.perguntas = List.of(perguntas);
  }

  public boolean envolveDinheiro() {
    return envolveDinheiro;
  }

  /** O nome é o mesmo: o que a pessoa conta aqui é o que uma regra pode segurar. */
  public Momento momento() {
    return Momento.valueOf(name());
  }

  List<Pergunta> perguntas() {
    return perguntas;
  }
}

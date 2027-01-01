package com.fksoftwares.focaai.domain.item;

/** O que muda quando a pessoa responde. */
public enum Acao {
  NENHUMA,
  /** Ciente do aviso antes: dispensa o alarme antes, nunca o da hora. */
  COMBINADO,
  /** Em um aviso com vários itens, pergunta de cada um. */
  UMA_POR_VEZ,
  FEITO,
  VOU_AGORA,
  FOCO,
  EM_10_MIN,
  EM_30_MIN,
  MAIS_TARDE,
  AMANHA,
  EM_3_DIAS,
  PULAR,
  SOLTAR,
  REMARCAR
}

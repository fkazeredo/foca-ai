package com.fksoftwares.focaai.domain.relatorio;

/** Como terminou o que estava no plano. A ordem é a do relatório. */
public enum Desfecho {
  FEITO,
  /** Começou e não disse que terminou. */
  INICIADO,
  PULADO,
  ABANDONADO,
  /** Ausência de resposta. Não quer dizer que não foi feito. */
  SEM_RESPOSTA
}

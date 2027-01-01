package com.fksoftwares.focaai.domain.relatorio;

/** As partes do relatório, na ordem em que aparecem. */
public enum Secao {
  RESUMO,
  PLANEJADO_E_FEITO,
  EVOLUCAO,
  DESFECHOS,
  ROTINAS,
  ITENS,
  FICOU_PARA_DEPOIS,
  PARTES_DO_DIA,
  REMEDIOS,
  SONO,
  HUMOR_E_ENERGIA,
  FOCO,
  DECISOES,
  OBSERVACOES;

  /** Saúde e texto livre só saem do app quando a pessoa marca. */
  public boolean reservada() {
    return this == REMEDIOS
        || this == SONO
        || this == HUMOR_E_ENERGIA
        || this == OBSERVACOES;
  }
}

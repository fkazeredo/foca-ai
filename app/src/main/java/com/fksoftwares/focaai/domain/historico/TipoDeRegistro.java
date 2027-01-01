package com.fksoftwares.focaai.domain.historico;

import java.util.EnumSet;
import java.util.Set;

/** Tudo o que acontece fica gravado, mesmo o que nenhuma tela mostra ainda. */
public enum TipoDeRegistro {
  FEITO,
  INICIADO,
  PULADO,
  ABANDONADO,
  FOCO,
  DESCANSO,
  ADIAMENTO,
  DISTRACAO,
  SAIDA,
  COMPRA_ADIADA,
  COMPRA_DESCARTADA,
  COMPRA_FEITA,
  DECISAO_ADIADA,
  DECISAO_DESCARTADA,
  DECISAO_FEITA,
  PAUSA,
  CRIADO,
  ALTERADO,
  EXCLUIDO,
  DESMARCADO,
  ETAPA_FEITA,
  MUDOU_DE_DIA,
  FORA_DO_DIA,
  FERIADO;

  private static final Set<TipoDeRegistro> SO_GUARDADOS =
      EnumSet.of(
          CRIADO, ALTERADO, EXCLUIDO, DESMARCADO, ETAPA_FEITA, MUDOU_DE_DIA, FORA_DO_DIA, FERIADO);

  /** Entra na lista do Histórico. Os outros são mudanças no plano, e não algo que aconteceu. */
  public boolean aparece() {
    return !SO_GUARDADOS.contains(this);
  }

  /** Encerra o item naquele dia. */
  public boolean encerra() {
    return this == FEITO || this == PULADO || this == ABANDONADO || this == COMPRA_FEITA;
  }
}

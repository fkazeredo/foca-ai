package com.fksoftwares.focaai.domain.relatorio;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Pontos de partida para exportar. A pessoa ainda marca e desmarca cada parte. */
public enum Modelo {
  COMPLETO(secao -> !secao.reservada()),
  DIA_A_DIA(
      EnumSet.of(
              Secao.RESUMO,
              Secao.PLANEJADO_E_FEITO,
              Secao.EVOLUCAO,
              Secao.DESFECHOS,
              Secao.ROTINAS,
              Secao.FICOU_PARA_DEPOIS,
              Secao.PARTES_DO_DIA,
              Secao.DECISOES)
          ::contains),
  SAUDE(
      EnumSet.of(
              Secao.RESUMO,
              Secao.EVOLUCAO,
              Secao.PARTES_DO_DIA,
              Secao.REMEDIOS,
              Secao.SONO,
              Secao.HUMOR_E_ENERGIA)
          ::contains);

  private final Predicate<Secao> inclui;

  Modelo(Predicate<Secao> inclui) {
    this.inclui = inclui;
  }

  public Set<Secao> secoes() {
    return Arrays.stream(Secao.values()).filter(inclui).collect(Collectors.toSet());
  }
}

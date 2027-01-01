package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import java.time.LocalDate;

/**
 * Por que algo vem antes de outra coisa, da mais forte para a mais fraca. A escolha da pessoa vale
 * mais que o prazo; o prazo, mais que a consequência. O que pode esperar não sobe nem com prazo.
 */
public enum Relevancia {
  ESCOLHIDA,
  VENCEU,
  VENCE_HOJE,
  TEM_CONSEQUENCIA,
  VENCE_LOGO,
  NORMAL,
  PODE_ESPERAR;

  private static final int DIAS_DE_ANTECEDENCIA = 2;

  public static Relevancia de(Item item, LocalDate dia) {
    if (item.primeiraEm(dia)) return ESCOLHIDA;
    var detalhes = item.plano(dia).detalhes();
    if (detalhes.prioridade() == Prioridade.BAIXA) return PODE_ESPERAR;
    var prazo = detalhes.prazo().orElse(LocalDate.MAX);
    if (prazo.isBefore(dia)) return VENCEU;
    if (prazo.equals(dia)) return VENCE_HOJE;
    if (detalhes.prioridade() == Prioridade.ALTA) return TEM_CONSEQUENCIA;
    return prazo.isAfter(dia.plusDays(DIAS_DE_ANTECEDENCIA)) ? NORMAL : VENCE_LOGO;
  }

  /** O que continua à vista com pouca energia. */
  public boolean importa() {
    return compareTo(TEM_CONSEQUENCIA) <= 0;
  }
}

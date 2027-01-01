package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import java.util.List;

/** Quanto tempo uma compra espera. A pessoa escolhe; o app só sugere, conforme o preço. */
public final class EsperaDeCompra {
  public static final int UM_DIA = 24 * 60;

  /** As esperas prontas. Qualquer outra, de um dia ao maior prazo, também vale. */
  public static final List<Integer> DIAS = List.of(1, 3, 7, 15, 30, 60);

  public static final int MAIOR_EM_DIAS = 365;

  private EsperaDeCompra() {}

  /** Quanto mais caro, mais tempo. Sem preço, alguns dias bastam para descobrir quanto é. */
  static int sugeridaPara(Dinheiro valor) {
    return UM_DIA * diasPara(valor.emCentavos() / 100);
  }

  private static int diasPara(long inteiros) {
    if (inteiros == 0) return 3;
    if (inteiros <= 100) return 1;
    if (inteiros <= 300) return 3;
    if (inteiros <= 1000) return 7;
    return inteiros <= 3000 ? 15 : 30;
  }
}

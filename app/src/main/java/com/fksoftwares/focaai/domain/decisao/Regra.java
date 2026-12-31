package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.Objects;

/** O que a pessoa combinou com ela mesma, com calma: acima deste valor, esperar tantos dias. */
public final class Regra {
  private static final int MAXIMO_DE_DIAS = 30;

  private final Id id;
  private final Dinheiro limite;
  private final int dias;

  public Regra(Id id, Dinheiro limite, int dias) {
    exigir(!limite.negativo(), Frase.ERRO_VALOR_NEGATIVO);
    exigir(dias >= 1 && dias <= MAXIMO_DE_DIAS, Frase.ERRO_REGRA_DIAS);
    this.id = Objects.requireNonNull(id);
    this.limite = limite;
    this.dias = dias;
  }

  public static Regra nova(Dinheiro limite, int dias) {
    return new Regra(Id.novo(), limite, dias);
  }

  /** Limite zero vale para qualquer compra, mesmo sem saber o preço. */
  public boolean vale(Dilema dilema) {
    return dilema.caminho().envolveDinheiro()
        && (!limite.positivo() || dilema.valor().subtrair(limite).positivo());
  }

  public Texto texto() {
    if (!limite.positivo())
      return dias == 1
          ? Texto.de(Frase.REGRA_QUALQUER_UM_DIA)
          : Texto.de(Frase.REGRA_QUALQUER_DIAS, dias);
    return dias == 1
        ? Texto.de(Frase.REGRA_UM_DIA, limite)
        : Texto.de(Frase.REGRA_DIAS, limite, dias);
  }

  public Id id() {
    return id;
  }

  public Dinheiro limite() {
    return limite;
  }

  public int dias() {
    return dias;
  }
}

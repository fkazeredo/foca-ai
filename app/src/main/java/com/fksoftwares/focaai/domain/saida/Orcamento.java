package com.fksoftwares.focaai.domain.saida;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;

/** Quanto levar e quanto não tocar porque é da volta. Limite zero significa sem limite. */
public final class Orcamento {
  private final Dinheiro limite;
  private final Dinheiro reserva;

  public Orcamento(Dinheiro limite, Dinheiro reserva) {
    exigir(!limite.negativo() && !reserva.negativo(), Frase.ERRO_VALORES_NEGATIVOS);
    exigir(
        !limite.positivo() || !limite.subtrair(reserva).negativo(),
        Frase.ERRO_RESERVA_MAIOR);
    this.limite = limite;
    this.reserva = reserva;
  }

  public Dinheiro limite() {
    return limite;
  }

  public Dinheiro reserva() {
    return reserva;
  }

  public Dinheiro paraGastar() {
    return limite.subtrair(reserva);
  }

  public boolean temLimite() {
    return limite.positivo();
  }
}

package com.fksoftwares.focaai.domain.estoque;

import java.time.LocalDate;
import java.util.Optional;

/** Até quando dá para tomar com o que a pessoa tem. */
public final class Previsao {
  private final Estoque estoque;
  private final LocalDate falta;
  private final int semResposta;

  Previsao(Estoque estoque, LocalDate falta, int semResposta) {
    this.estoque = estoque;
    this.falta = falta;
    this.semResposta = semResposta;
  }

  public Estoque estoque() {
    return estoque;
  }

  /** O primeiro dia em que não há o bastante. Vazio quando ainda está longe. */
  public Optional<LocalDate> falta() {
    return Optional.ofNullable(falta);
  }

  /** Doses de dias anteriores sem resposta. Contam como tomadas, para o aviso não atrasar. */
  public int semResposta() {
    return semResposta;
  }

  public boolean acabando(LocalDate dia, int dias) {
    return falta != null && !falta.minusDays(dias).isAfter(dia);
  }
}

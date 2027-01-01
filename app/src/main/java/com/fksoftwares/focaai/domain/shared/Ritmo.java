package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import java.time.LocalTime;
import java.util.Objects;

/** As horas que a pessoa chama de manhã e de noite, e o quanto o app insiste sem resposta. */
public final class Ritmo {
  public static final int MAXIMO_DE_VEZES = 3;
  private static final Ritmo PADRAO = new Ritmo(LocalTime.of(9, 0), LocalTime.of(19, 0), 10, 3);

  private final LocalTime manha;
  private final LocalTime noite;
  private final int intervalo;
  private final int vezes;

  /**
   * @param intervalo minutos entre uma pergunta e a seguinte
   * @param vezes quantas vezes perguntar depois da hora
   */
  public Ritmo(LocalTime manha, LocalTime noite, int intervalo, int vezes) {
    exigir(!manha.isBefore(Virada.HORA) && manha.isBefore(noite), Frase.ERRO_MANHA_E_NOITE);
    exigir(intervalo >= 5 && intervalo <= 60, Frase.ERRO_INTERVALO_DAS_PERGUNTAS);
    exigir(vezes >= 1 && vezes <= MAXIMO_DE_VEZES, Frase.ERRO_INTERVALO_DAS_PERGUNTAS);
    this.manha = Objects.requireNonNull(manha);
    this.noite = Objects.requireNonNull(noite);
    this.intervalo = intervalo;
    this.vezes = vezes;
  }

  public static Ritmo padrao() {
    return PADRAO;
  }

  public LocalTime manha() {
    return manha;
  }

  public LocalTime noite() {
    return noite;
  }

  public int intervalo() {
    return intervalo;
  }

  public int vezes() {
    return vezes;
  }
}

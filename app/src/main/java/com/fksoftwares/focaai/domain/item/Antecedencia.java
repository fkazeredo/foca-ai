package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Tempo;

/**
 * Quantos minutos antes a notificação e o alarme chegam, de um minuto a um ano. Zero não avisa
 * antes; a hora toca sempre.
 */
public final class Antecedencia {
  public static final int LIMITE = 365 * Tempo.UM_DIA;

  private static final Antecedencia PADRAO = new Antecedencia(10, 5);
  private static final Antecedencia NENHUMA = new Antecedencia(0, 0);

  private final int notificacao;
  private final int alarme;

  private Antecedencia(int notificacao, int alarme) {
    exigir(notificacao >= 0 && notificacao <= LIMITE, Frase.ERRO_ANTECEDENCIA);
    exigir(alarme >= 0 && alarme <= LIMITE, Frase.ERRO_ANTECEDENCIA);
    this.notificacao = notificacao;
    this.alarme = alarme;
  }

  public static Antecedencia de(int notificacao, int alarme) {
    return new Antecedencia(notificacao, alarme);
  }

  public static Antecedencia emDias(int notificacao, int alarme) {
    return new Antecedencia(notificacao * Tempo.UM_DIA, alarme * Tempo.UM_DIA);
  }

  public static Antecedencia padrao() {
    return PADRAO;
  }

  public static Antecedencia nenhuma() {
    return NENHUMA;
  }

  public int notificacao() {
    return notificacao;
  }

  public int alarme() {
    return alarme;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Antecedencia
        && ((Antecedencia) outro).notificacao == notificacao
        && ((Antecedencia) outro).alarme == alarme;
  }

  @Override
  public int hashCode() {
    return 31 * notificacao + alarme;
  }
}

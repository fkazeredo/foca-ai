package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;

/** Quantos minutos antes a notificação e o alarme chegam. Zero não avisa antes; a hora toca sempre. */
public final class Antecedencia {
  private static final int UM_DIA = 24 * 60;
  private static final int LIMITE = 7 * UM_DIA;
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
    return new Antecedencia(notificacao * UM_DIA, alarme * UM_DIA);
  }

  public int notificacaoEmDias() {
    return notificacao / UM_DIA;
  }

  public int alarmeEmDias() {
    return alarme / UM_DIA;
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

package com.fksoftwares.focaai.domain.shared;

/** Uma quantidade de tempo dita em palavras: 10 min, 1h30, 2 dias. */
public final class Tempo {
  public static final int UMA_HORA = 60;
  public static final int UM_DIA = 24 * UMA_HORA;

  private Tempo() {}

  public static Texto emPalavras(long minutos) {
    long dias = minutos / UM_DIA;
    long resto = minutos % UM_DIA;
    if (dias == 0) return horas(resto);
    var emDias = dias == 1 ? Texto.de(Frase.TEMPO_UM_DIA) : Texto.de(Frase.TEMPO_DIAS, dias);
    return resto == 0 ? emDias : Texto.de(Frase.TEMPO_DIAS_E_HORAS, emDias, horas(resto));
  }

  private static Texto horas(long minutos) {
    if (minutos < UMA_HORA) return Texto.de(Frase.TEMPO_MINUTOS, minutos);
    long resto = minutos % UMA_HORA;
    return resto == 0
        ? Texto.de(Frase.TEMPO_HORAS, minutos / UMA_HORA)
        : Texto.de(
            Frase.TEMPO_HORAS_E_MINUTOS, minutos / UMA_HORA, String.format("%02d", resto));
  }
}

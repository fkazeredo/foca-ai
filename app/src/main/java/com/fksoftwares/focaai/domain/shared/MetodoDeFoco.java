package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import java.util.List;

/** Como dividir o tempo entre foco e descanso. Zero minutos de foco conta sem limite. */
public final class MetodoDeFoco {
  private static final String MEU = "MEU";
  private static final int PAUSA_LONGA = 15;

  /** Cinco minutos para sair do lugar. No fim, a pessoa decide se continua. */
  public static final MetodoDeFoco INICIO_CURTO = new MetodoDeFoco("INICIO", 5, 5, 0);

  public static final MetodoDeFoco POMODORO = new MetodoDeFoco("POMODORO", 25, 5, 4);

  /** Conta para cima; a pausa acompanha o esforço. */
  public static final MetodoDeFoco FLOWTIME = new MetodoDeFoco("FLOWTIME", 0, 0, 0);

  /** Conta para cima, e a pessoa escolhe a hora de pausar. */
  public static final MetodoDeFoco LIVRE = new MetodoDeFoco("LIVRE", 0, 5, 0);

  public static final List<MetodoDeFoco> PRONTOS =
      List.of(INICIO_CURTO, POMODORO, FLOWTIME, LIVRE);

  private final String codigo;
  private final int minutos;
  private final int pausa;
  private final int blocos;

  private MetodoDeFoco(String codigo, int minutos, int pausa, int blocos) {
    this.codigo = codigo;
    this.minutos = minutos;
    this.pausa = pausa;
    this.blocos = blocos;
  }

  public static MetodoDeFoco personalizado(int minutos, int pausa, int blocos) {
    exigir(minutos >= 1 && minutos <= 240, Frase.ERRO_MINUTOS_DE_FOCO);
    exigir(pausa >= 1 && pausa <= 60, Frase.ERRO_MINUTOS_DE_PAUSA);
    exigir(blocos >= 1 && blocos <= 12, Frase.ERRO_BLOCOS);
    return new MetodoDeFoco(
        String.join(":", MEU, "" + minutos, "" + pausa, "" + blocos), minutos, pausa, blocos);
  }

  public static MetodoDeFoco de(String codigo) {
    if (codigo.startsWith(MEU + ":")) {
      var partes = codigo.split(":");
      return personalizado(
          Integer.parseInt(partes[1]), Integer.parseInt(partes[2]), Integer.parseInt(partes[3]));
    }
    return PRONTOS.stream()
        .filter(metodo -> metodo.codigo.equals(codigo))
        .findFirst()
        .orElse(INICIO_CURTO);
  }

  /** No Flowtime, 1 minuto a cada 5 de foco. No Pomodoro, o quarto bloco pede a pausa longa. */
  public int pausaApos(long segundosDeFoco, int bloco) {
    if (pausa == 0) return (int) Math.max(1, segundosDeFoco / 60 / 5);
    return equals(POMODORO) && bloco % blocos == 0 ? PAUSA_LONGA : pausa;
  }

  public boolean meu() {
    return codigo.startsWith(MEU);
  }

  /** Só o personalizado tem fim: os blocos que a pessoa planejou. */
  public boolean completa(int bloco) {
    return meu() && bloco >= blocos;
  }

  public String codigo() {
    return codigo;
  }

  public int minutos() {
    return minutos;
  }

  public int pausa() {
    return pausa;
  }

  /** Zero quando o método não conta blocos. */
  public int blocos() {
    return blocos;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof MetodoDeFoco && ((MetodoDeFoco) outro).codigo.equals(codigo);
  }

  @Override
  public int hashCode() {
    return codigo.hashCode();
  }
}

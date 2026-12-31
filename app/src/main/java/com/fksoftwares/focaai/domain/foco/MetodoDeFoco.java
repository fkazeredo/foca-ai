package com.fksoftwares.focaai.domain.foco;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import java.util.List;

/** Como dividir o tempo entre foco e descanso. Zero minutos de foco conta sem limite. */
public final class MetodoDeFoco {
  private static final int BLOCOS_ATE_A_PAUSA_LONGA = 4;
  private static final int PAUSA_LONGA = 15;

  public static final MetodoDeFoco POMODORO = new MetodoDeFoco("POMODORO", "Pomodoro", 25, 5);
  public static final MetodoDeFoco CURTO = new MetodoDeFoco("CURTO", "Curto", 15, 5);
  public static final MetodoDeFoco INICIO = new MetodoDeFoco("INICIO", "Só 5 min", 5, 5);
  public static final MetodoDeFoco LONGO = new MetodoDeFoco("LONGO", "Longo", 50, 10);
  public static final MetodoDeFoco FLOWTIME = new MetodoDeFoco("FLOWTIME", "Flowtime", 0, 0);
  public static final MetodoDeFoco LIVRE = new MetodoDeFoco("LIVRE", "Livre", 0, 5);
  public static final List<MetodoDeFoco> PRONTOS =
      List.of(POMODORO, CURTO, INICIO, LONGO, FLOWTIME, LIVRE);

  private final String codigo;
  private final String nome;
  private final int minutos;
  private final int pausa;

  private MetodoDeFoco(String codigo, String nome, int minutos, int pausa) {
    this.codigo = codigo;
    this.nome = nome;
    this.minutos = minutos;
    this.pausa = pausa;
  }

  public static MetodoDeFoco personalizado(int minutos, int pausa) {
    exigir(minutos >= 1 && minutos <= 240, "Use de 1 a 240 minutos de foco");
    exigir(pausa >= 1 && pausa <= 60, "Use de 1 a 60 minutos de pausa");
    return new MetodoDeFoco("MEU:" + minutos + ":" + pausa, "Meu tempo", minutos, pausa);
  }

  public static MetodoDeFoco de(String codigo) {
    if (codigo.startsWith("MEU:")) {
      var partes = codigo.split(":");
      return personalizado(Integer.parseInt(partes[1]), Integer.parseInt(partes[2]));
    }
    return PRONTOS.stream()
        .filter(metodo -> metodo.codigo.equals(codigo))
        .findFirst()
        .orElse(POMODORO);
  }

  /** No Flowtime a pausa acompanha o esforço: 1 minuto a cada 5 de foco. */
  int pausaApos(long segundosDeFoco, int bloco) {
    if (pausa == 0) return (int) Math.max(1, segundosDeFoco / 60 / 5);
    boolean pedePausaLonga =
        codigo.equals(POMODORO.codigo) && bloco % BLOCOS_ATE_A_PAUSA_LONGA == 0;
    return pedePausaLonga ? PAUSA_LONGA : pausa;
  }

  public boolean temCiclos() {
    return codigo.equals(POMODORO.codigo);
  }

  public String codigo() {
    return codigo;
  }

  public String nome() {
    return nome;
  }

  public int minutos() {
    return minutos;
  }

  public int pausa() {
    return pausa;
  }
}

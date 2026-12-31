package com.fksoftwares.focaai.domain;

public record Foco(long inicio, long segundos, long duracao, boolean pausado, long origem) {
  public static Foco iniciar(long agora, long total) {
    if (total < 0) throw new IllegalArgumentException();
    return new Foco(agora, 0, total, false, 0);
  }

  public static Foco iniciar(long agora, long total, long monotono) {
    return iniciar(agora, total).ancorar(monotono);
  }

  public Foco ancorar(long monotono) {
    return new Foco(inicio, segundos, duracao, pausado, monotono);
  }

  public long medir(long agora, long monotono) {
    return decorrido(origem > 0 && monotono >= origem ? inicio + monotono - origem : agora);
  }

  public Foco sincronizar(long agora, long monotono, boolean reiniciado) {
    if (pausado) return this;
    if (!reiniciado && origem > 0 && monotono >= origem)
      return new Foco(agora - (monotono - origem), segundos, duracao, false, origem);
    return new Foco(agora, decorrido(agora), duracao, false, monotono);
  }

  public long decorrido(long agora) {
    long tempo = segundos + (pausado ? 0 : Math.max(0, agora - inicio) / 1000);
    return duracao == 0 ? tempo : Math.min(tempo, duracao);
  }

  public long restante(long agora) {
    return duracao - decorrido(agora);
  }

  public Foco pausar(long agora) {
    if (pausado) throw new IllegalStateException();
    return new Foco(agora, decorrido(agora), duracao, true, 0);
  }

  public Foco retomar(long agora) {
    if (!pausado) throw new IllegalStateException();
    return new Foco(agora, segundos, duracao, false, 0);
  }

  public long fim() {
    return pausado || duracao == 0 ? 0 : inicio + (duracao - segundos) * 1000;
  }
}

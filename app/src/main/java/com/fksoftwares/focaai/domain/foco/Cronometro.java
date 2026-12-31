package com.fksoftwares.focaai.domain.foco;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;

/** Contagem que sobrevive a pausas, mudança de hora e reinício. Duração zero conta sem limite. */
public final class Cronometro {
  private final Instante referencia;
  private final long acumulado;
  private final long duracao;
  private final boolean pausado;

  public Cronometro(Instante referencia, long acumulado, long duracao, boolean pausado) {
    exigir(duracao >= 0 && acumulado >= 0, Frase.ERRO_TEMPO_DA_SESSAO);
    this.referencia = referencia;
    this.acumulado = duracao == 0 ? acumulado : Math.min(acumulado, duracao);
    this.duracao = duracao;
    this.pausado = pausado;
  }

  static Cronometro iniciar(long duracao, Instante agora) {
    return new Cronometro(agora, 0, duracao, false);
  }

  public long medir(Instante agora) {
    if (pausado) return acumulado;
    boolean mesmoBoot = agora.monotonico() >= referencia.monotonico();
    long decorrido =
        mesmoBoot
            ? agora.monotonico() - referencia.monotonico()
            : agora.epoch() - referencia.epoch();
    long total = acumulado + Math.max(0, decorrido) / 1000;
    return duracao == 0 ? total : Math.min(total, duracao);
  }

  long restante(Instante agora) {
    return duracao - medir(agora);
  }

  boolean temLimite() {
    return duracao > 0;
  }

  Cronometro pausar(Instante agora) {
    return new Cronometro(agora, medir(agora), duracao, true);
  }

  Cronometro continuar(Instante agora) {
    return new Cronometro(agora, acumulado, duracao, false);
  }

  Cronometro estender(long segundos, Instante agora) {
    return new Cronometro(agora, medir(agora), duracao + segundos, pausado);
  }

  Cronometro sincronizar(Instante agora) {
    return pausado ? this : continuarDe(medir(agora), agora);
  }

  /** Depois de religar, só o relógio civil sabe quanto tempo passou. */
  Cronometro sincronizarAposReinicio(Instante agora) {
    if (pausado) return this;
    long decorrido = Math.max(0, agora.epoch() - referencia.epoch()) / 1000;
    return continuarDe(acumulado + decorrido, agora);
  }

  private Cronometro continuarDe(long segundos, Instante agora) {
    return new Cronometro(agora, segundos, duracao, false);
  }

  public Instante referencia() {
    return referencia;
  }

  public long acumulado() {
    return acumulado;
  }

  public long duracao() {
    return duracao;
  }

  public boolean pausado() {
    return pausado;
  }
}

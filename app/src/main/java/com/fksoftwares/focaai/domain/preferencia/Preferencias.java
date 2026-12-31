package com.fksoftwares.focaai.domain.preferencia;

import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;

/** Escolhas de uso. Imutável: cada mudança gera uma nova versão. */
public final class Preferencias {
  public enum Tema {
    SISTEMA,
    CLARO,
    ESCURO
  }

  private final Tema tema;
  private final boolean coresDoAparelho;
  private final boolean essencial;
  private final boolean titulosNosAvisos;
  private final boolean dicas;
  private final boolean telaProtegida;
  private final boolean tourVisto;
  private final MetodoDeFoco metodo;
  private final String som;

  public Preferencias(
      Tema tema,
      boolean coresDoAparelho,
      boolean essencial,
      boolean titulosNosAvisos,
      boolean dicas,
      boolean telaProtegida,
      boolean tourVisto,
      MetodoDeFoco metodo,
      String som) {
    this.tema = tema;
    this.coresDoAparelho = coresDoAparelho;
    this.essencial = essencial;
    this.titulosNosAvisos = titulosNosAvisos;
    this.dicas = dicas;
    this.telaProtegida = telaProtegida;
    this.tourVisto = tourVisto;
    this.metodo = metodo;
    this.som = som;
  }

  public static Preferencias iniciais() {
    return new Preferencias(
        Tema.SISTEMA, false, false, true, false, false, false, MetodoDeFoco.INICIO_CURTO, "");
  }

  public Preferencias comTema(Tema novo) {
    return new Preferencias(
        novo, coresDoAparelho, essencial, titulosNosAvisos, dicas, telaProtegida, tourVisto, metodo, som);
  }

  public Preferencias comCoresDoAparelho(boolean sim) {
    return new Preferencias(
        tema, sim, essencial, titulosNosAvisos, dicas, telaProtegida, tourVisto, metodo, som);
  }

  public Preferencias comEssencial(boolean sim) {
    return new Preferencias(
        tema, coresDoAparelho, sim, titulosNosAvisos, dicas, telaProtegida, tourVisto, metodo, som);
  }

  public Preferencias comTitulosNosAvisos(boolean sim) {
    return new Preferencias(
        tema, coresDoAparelho, essencial, sim, dicas, telaProtegida, tourVisto, metodo, som);
  }

  public Preferencias comDicas(boolean sim) {
    return new Preferencias(
        tema, coresDoAparelho, essencial, titulosNosAvisos, sim, telaProtegida, tourVisto, metodo, som);
  }

  public Preferencias comTelaProtegida(boolean sim) {
    return new Preferencias(
        tema, coresDoAparelho, essencial, titulosNosAvisos, dicas, sim, tourVisto, metodo, som);
  }

  public Preferencias comTourVisto() {
    return new Preferencias(
        tema, coresDoAparelho, essencial, titulosNosAvisos, dicas, telaProtegida, true, metodo, som);
  }

  public Preferencias comMetodo(MetodoDeFoco novo) {
    return new Preferencias(
        tema, coresDoAparelho, essencial, titulosNosAvisos, dicas, telaProtegida, tourVisto, novo, som);
  }

  public Preferencias comSom(String novo) {
    return new Preferencias(
        tema,
        coresDoAparelho,
        essencial,
        titulosNosAvisos,
        dicas,
        telaProtegida,
        tourVisto,
        metodo,
        novo);
  }

  public Tema tema() {
    return tema;
  }

  public boolean coresDoAparelho() {
    return coresDoAparelho;
  }

  public boolean essencial() {
    return essencial;
  }

  public boolean titulosNosAvisos() {
    return titulosNosAvisos;
  }

  public boolean dicas() {
    return dicas;
  }

  public boolean telaProtegida() {
    return telaProtegida;
  }

  public boolean tourVisto() {
    return tourVisto;
  }

  /** Vale para a tarefa que não tem um método próprio. */
  public MetodoDeFoco metodo() {
    return metodo;
  }

  /** O endereço do som dos alarmes. Vazio usa o padrão do aparelho. */
  public String som() {
    return som;
  }
}

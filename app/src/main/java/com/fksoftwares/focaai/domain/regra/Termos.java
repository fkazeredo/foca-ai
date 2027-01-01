package com.fksoftwares.focaai.domain.regra;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import com.fksoftwares.focaai.domain.shared.Titulo;
import com.fksoftwares.focaai.domain.shared.Madrugada;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;

/** O que uma regra diz: quando vale, em que condição, o que fazer no lugar e quantas exceções. */
public final class Termos {
  public static final int MAXIMO_DE_EXCECOES = 2;
  private static final int MAXIMO_DE_VEZES = 3;
  private static final int UMA_HORA = 60;
  private static final int UM_DIA = 24 * UMA_HORA;
  private static final int ESPERA_MINIMA = 10;
  private static final int ESPERA_MAXIMA = 30 * UM_DIA;

  private final Momento momento;
  private final Dinheiro limite;
  private final LocalTime depoisDas;
  private final int vez;
  private final Atitude atitude;
  private final int espera;
  private final String outraCoisa;
  private final int excecoes;
  private final boolean ligada;

  /**
   * @param depoisDas nula quando vale o dia inteiro
   * @param espera em minutos; só conta quando a atitude é esperar
   * @param outraCoisa nas palavras da pessoa; vazia nas outras atitudes
   */
  public Termos(
      Momento momento,
      Dinheiro limite,
      LocalTime depoisDas,
      int vez,
      Atitude atitude,
      int espera,
      String outraCoisa,
      int excecoes,
      boolean ligada) {
    this.momento = Objects.requireNonNull(momento);
    this.atitude = Objects.requireNonNull(atitude);
    exigir(momento.atitudes().contains(atitude), Frase.ERRO_REGRA_ATITUDE);
    exigir(!limite.negativo(), Frase.ERRO_VALOR_NEGATIVO);
    exigir(vez >= 1 && vez <= MAXIMO_DE_VEZES, Frase.ERRO_REGRA_VEZES);
    exigir(excecoes >= 0 && excecoes <= MAXIMO_DE_EXCECOES, Frase.ERRO_REGRA_EXCECOES);
    exigir(
        atitude != Atitude.ESPERAR || (espera >= minima(momento) && espera <= ESPERA_MAXIMA),
        Frase.ERRO_REGRA_ESPERA);
    exigir(
        atitude != Atitude.OUTRA_COISA
            || (!outraCoisa.isBlank() && outraCoisa.trim().length() <= Titulo.LIMITE),
        Frase.ERRO_REGRA_SEM_TROCA);
    this.limite = momento.temValor() ? limite : Dinheiro.ZERO;
    this.depoisDas = depoisDas;
    this.vez = momento.contaVezes() ? vez : 1;
    this.espera = atitude == Atitude.ESPERAR ? espera : 0;
    this.outraCoisa = atitude == Atitude.OUTRA_COISA ? outraCoisa.trim() : "";
    this.excecoes = excecoes;
    this.ligada = ligada;
  }

  /** Uma pausa curta não segura uma compra; uma noite, sim. */
  private static int minima(Momento momento) {
    return momento == Momento.COMPRAR ? UM_DIA : ESPERA_MINIMA;
  }

  /** O ponto de partida de cada momento, com a primeira atitude dele. */
  public static Termos de(Momento momento, String outraCoisa) {
    int espera = momento == Momento.RESPONDER ? UMA_HORA / 2 : UM_DIA;
    return new Termos(
        momento,
        Dinheiro.ZERO,
        null,
        1,
        momento.atitudes().get(0),
        espera,
        outraCoisa,
        momento.excecoesIniciais(),
        true);
  }

  public Termos acimaDe(Dinheiro novo) {
    return new Termos(
        momento, novo, depoisDas, vez, atitude, espera, outraCoisa, excecoes, ligada);
  }

  public Termos depoisDas(LocalTime nova) {
    return new Termos(momento, limite, nova, vez, atitude, espera, outraCoisa, excecoes, ligada);
  }

  public Termos naVez(int nova) {
    return new Termos(
        momento, limite, depoisDas, nova, atitude, espera, outraCoisa, excecoes, ligada);
  }

  public Termos esperando(int minutos) {
    return new Termos(
        momento,
        limite,
        depoisDas,
        vez,
        Atitude.ESPERAR,
        minutos,
        outraCoisa,
        excecoes,
        ligada);
  }

  public Termos comExcecoes(int novas) {
    return new Termos(
        momento, limite, depoisDas, vez, atitude, espera, outraCoisa, novas, ligada);
  }

  public Termos ligada(boolean sim) {
    return new Termos(
        momento, limite, depoisDas, vez, atitude, espera, outraCoisa, excecoes, sim);
  }

  /** Limite zero vale para qualquer valor, mesmo sem saber o preço. */
  boolean vale(Impulso impulso, int vezAtual) {
    return ligada
        && impulso.momento() == momento
        && (!limite.positivo() || impulso.valor().subtrair(limite).positivo())
        && (depoisDas == null || desdeAVirada(impulso.quando().toLocalTime()) >= inicio())
        && vezAtual >= vez;
  }

  private int inicio() {
    return depoisDas == null ? 0 : desdeAVirada(depoisDas);
  }

  /** À 1h ainda é a noite anterior: vem depois das 22h, e não antes. */
  static int desdeAVirada(LocalTime hora) {
    return Math.floorMod(hora.toSecondOfDay() / 60 - Madrugada.FIM.toSecondOfDay() / 60, UM_DIA);
  }

  /** Alguma parte ficou mais fácil do que era. O que estava desligado não segurava nada. */
  boolean afrouxa(Termos antes) {
    return antes.ligada && (!ligada || maisFacil(antes));
  }

  private boolean maisFacil(Termos antes) {
    return limite.subtrair(antes.limite).positivo()
        || inicio() > antes.inicio()
        || vez > antes.vez
        || excecoes > antes.excecoes
        || espera < antes.espera;
  }

  boolean mesmaSituacao(Termos outros) {
    return momento == outros.momento
        && limite.equals(outros.limite)
        && Objects.equals(depoisDas, outros.depoisDas)
        && vez == outros.vez;
  }

  /** Por extenso: "Antes de comprar acima de R$ 200, espero até amanhã." */
  public Texto texto() {
    return Texto.de(Frase.REGRA_INTEIRA, situacao(), fazer());
  }

  private Texto situacao() {
    var partes = new ArrayList<Texto>();
    partes.add(momento.texto());
    if (limite.positivo()) partes.add(Texto.de(Frase.SE_ACIMA_DE, limite));
    if (vez > 1) partes.add(Texto.de(Frase.SE_NA_VEZ, vez));
    if (depoisDas != null) partes.add(Texto.de(Frase.SE_DEPOIS_DAS, depoisDas));
    return Texto.junto(partes);
  }

  /** O que a pessoa se propôs a fazer, na primeira pessoa. */
  public Texto fazer() {
    switch (atitude) {
      case ESPERAR:
        if (espera < UMA_HORA) return Texto.de(Frase.FACO_ESPERO_MINUTOS, espera);
        if (espera == UMA_HORA) return Texto.de(Frase.FACO_ESPERO_1_HORA);
        if (espera < UM_DIA) return Texto.de(Frase.FACO_ESPERO_HORAS, espera / UMA_HORA);
        if (espera == UM_DIA) return Texto.de(Frase.FACO_ESPERO_ATE_AMANHA);
        return Texto.de(Frase.FACO_ESPERO_DIAS, espera / UM_DIA);
      case OUTRA_COISA:
        return Texto.livre(
            outraCoisa.substring(0, 1).toLowerCase() + outraCoisa.substring(1));
      default:
        return Texto.de(Frase.valueOf("FACO_" + atitude.name()));
    }
  }

  public Momento momento() {
    return momento;
  }

  public Dinheiro limite() {
    return limite;
  }

  public Optional<LocalTime> depoisDas() {
    return Optional.ofNullable(depoisDas);
  }

  public int vez() {
    return vez;
  }

  public Atitude atitude() {
    return atitude;
  }

  /** Em minutos. Zero quando a atitude não é esperar. */
  public int espera() {
    return espera;
  }

  public String outraCoisa() {
    return outraCoisa;
  }

  public int excecoes() {
    return excecoes;
  }

  public boolean ligada() {
    return ligada;
  }
}

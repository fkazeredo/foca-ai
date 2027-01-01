package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Tempo;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Campos que só alguns tipos usam. O que não foi informado fica neutro. */
public final class Detalhes {
  public static final int MAIOR_DURACAO = Tempo.UM_DIA;

  /** Uma viagem pode começar dias antes. */
  public static final int MAIOR_DESLOCAMENTO = 7 * Tempo.UM_DIA;

  private static final Detalhes NENHUM =
      new Detalhes("", 0, 0, 0, "", null, Dinheiro.ZERO, Prioridade.NORMAL, null);

  private final String descricao;
  private final int minutos;
  private final int preparo;
  private final int trajeto;
  private final String nota;
  private final LocalDate prazo;
  private final Dinheiro valor;
  private final Prioridade prioridade;
  private final MetodoDeFoco metodo;

  private Detalhes(
      String descricao,
      int minutos,
      int preparo,
      int trajeto,
      String nota,
      LocalDate prazo,
      Dinheiro valor,
      Prioridade prioridade,
      MetodoDeFoco metodo) {
    exigir(minutos >= 0 && minutos <= MAIOR_DURACAO, Frase.ERRO_DURACAO);
    exigir(preparo >= 0 && preparo <= MAIOR_DESLOCAMENTO, Frase.ERRO_PREPARO);
    exigir(trajeto >= 0 && trajeto <= MAIOR_DESLOCAMENTO, Frase.ERRO_TRAJETO);
    exigir(!valor.negativo(), Frase.ERRO_VALOR_NEGATIVO);
    this.descricao = descricao.trim();
    this.minutos = minutos;
    this.preparo = preparo;
    this.trajeto = trajeto;
    this.nota = nota.trim();
    this.prazo = prazo;
    this.valor = valor;
    this.prioridade = prioridade;
    this.metodo = metodo;
  }

  public static Detalhes nenhum() {
    return NENHUM;
  }

  /** O texto livre que a pessoa quer reler na hora de fazer. */
  public Detalhes descrevendo(String nova) {
    return new Detalhes(
        nova, minutos, preparo, trajeto, nota, prazo,
        valor, prioridade, metodo);
  }

  public Detalhes durando(int novos) {
    return new Detalhes(
        descricao, novos, preparo, trajeto, nota, prazo,
        valor, prioridade, metodo);
  }

  public Detalhes saindo(int novoPreparo, int novoTrajeto) {
    return new Detalhes(
        descricao, minutos, novoPreparo, novoTrajeto, nota, prazo,
        valor, prioridade, metodo);
  }

  public Detalhes anotando(String nova) {
    return new Detalhes(
        descricao, minutos, preparo, trajeto, nova, prazo,
        valor, prioridade, metodo);
  }

  public Detalhes ate(LocalDate novo) {
    return new Detalhes(
        descricao, minutos, preparo, trajeto, nota, novo,
        valor, prioridade, metodo);
  }

  public Detalhes custando(Dinheiro novo) {
    return new Detalhes(
        descricao, minutos, preparo, trajeto, nota, prazo,
        novo, prioridade, metodo);
  }

  public Detalhes com(Prioridade nova) {
    return new Detalhes(
        descricao, minutos, preparo, trajeto, nota, prazo,
        valor, nova, metodo);
  }

  /** Nulo deixa valer o método preferido. */
  public Detalhes focando(MetodoDeFoco novo) {
    return new Detalhes(
        descricao, minutos, preparo, trajeto, nota, prazo,
        valor, prioridade, novo);
  }

  public String descricao() {
    return descricao;
  }

  public int minutos() {
    return minutos;
  }

  public int preparo() {
    return preparo;
  }

  public int trajeto() {
    return trajeto;
  }

  /** O que levar, de quem se espera resposta, o mínimo: depende do tipo. */
  public String nota() {
    return nota;
  }

  public Optional<LocalDate> prazo() {
    return Optional.ofNullable(prazo);
  }

  public Dinheiro valor() {
    return valor;
  }

  public Prioridade prioridade() {
    return prioridade;
  }

  public Optional<MetodoDeFoco> metodo() {
    return Optional.ofNullable(metodo);
  }

  @Override
  public boolean equals(Object outro) {
    if (!(outro instanceof Detalhes)) return false;
    var outros = (Detalhes) outro;
    return descricao.equals(outros.descricao)
        && mesmoTempo(outros)
        && nota.equals(outros.nota)
        && Objects.equals(prazo, outros.prazo)
        && valor.equals(outros.valor)
        && prioridade == outros.prioridade
        && Objects.equals(metodo, outros.metodo);
  }

  /** Dura o mesmo e pede o mesmo tempo antes. */
  public boolean mesmoTempo(Detalhes outros) {
    return minutos == outros.minutos && preparo == outros.preparo && trajeto == outros.trajeto;
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        descricao, minutos, preparo, trajeto, nota, prazo, valor, prioridade, metodo);
  }
}

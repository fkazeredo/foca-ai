package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import java.time.LocalDate;
import java.util.Optional;

/** Campos que só alguns tipos usam. O que não foi informado fica neutro. */
public final class Detalhes {
  private static final int DIA_INTEIRO = 1440;
  private static final int MEIO_DIA = 720;
  private static final Detalhes NENHUM =
      new Detalhes(0, 0, 0, "", null, Dinheiro.ZERO, 0, Prioridade.NORMAL);

  private final int minutos;
  private final int preparo;
  private final int trajeto;
  private final String levar;
  private final LocalDate prazo;
  private final Dinheiro valor;
  private final int quantidade;
  private final Prioridade prioridade;

  private Detalhes(
      int minutos,
      int preparo,
      int trajeto,
      String levar,
      LocalDate prazo,
      Dinheiro valor,
      int quantidade,
      Prioridade prioridade) {
    exigir(minutos >= 0 && minutos <= DIA_INTEIRO, "Use uma duração de até 24 horas");
    exigir(preparo >= 0 && preparo <= MEIO_DIA, "Use até 12 horas de preparo");
    exigir(trajeto >= 0 && trajeto <= MEIO_DIA, "Use até 12 horas de trajeto");
    exigir(!valor.negativo(), "Use um valor positivo");
    exigir(quantidade >= 0, "A quantidade não pode ser negativa");
    this.minutos = minutos;
    this.preparo = preparo;
    this.trajeto = trajeto;
    this.levar = levar.trim();
    this.prazo = prazo;
    this.valor = valor;
    this.quantidade = quantidade;
    this.prioridade = prioridade;
  }

  public static Detalhes nenhum() {
    return NENHUM;
  }

  public Detalhes durando(int novos) {
    return new Detalhes(novos, preparo, trajeto, levar, prazo, valor, quantidade, prioridade);
  }

  public Detalhes saindo(int novoPreparo, int novoTrajeto) {
    return new Detalhes(
        minutos, novoPreparo, novoTrajeto, levar, prazo, valor, quantidade, prioridade);
  }

  public Detalhes levando(String novo) {
    return new Detalhes(minutos, preparo, trajeto, novo, prazo, valor, quantidade, prioridade);
  }

  public Detalhes ate(LocalDate novo) {
    return new Detalhes(minutos, preparo, trajeto, levar, novo, valor, quantidade, prioridade);
  }

  public Detalhes custando(Dinheiro novo) {
    return new Detalhes(minutos, preparo, trajeto, levar, prazo, novo, quantidade, prioridade);
  }

  public Detalhes restando(int nova) {
    return new Detalhes(minutos, preparo, trajeto, levar, prazo, valor, nova, prioridade);
  }

  public Detalhes com(Prioridade nova) {
    return new Detalhes(minutos, preparo, trajeto, levar, prazo, valor, quantidade, nova);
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

  public String levar() {
    return levar;
  }

  public Optional<LocalDate> prazo() {
    return Optional.ofNullable(prazo);
  }

  public Dinheiro valor() {
    return valor;
  }

  /** Quanto resta na caixa. Zero quando a pessoa não quis contar. */
  public int quantidade() {
    return quantidade;
  }

  public Prioridade prioridade() {
    return prioridade;
  }
}

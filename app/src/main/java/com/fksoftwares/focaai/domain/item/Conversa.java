package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Uma pergunta por vez, com respostas que cabem em botões. */
public final class Conversa {
  /** Como uma regra trata um botão. */
  public enum Porta {
    LIVRE,
    COM_REGRA,
    FECHADA
  }

  private final Texto titulo;
  private final Texto apoio;
  private final List<Resposta> respostas;

  Conversa(Texto titulo, Texto apoio, List<Resposta> respostas) {
    this.titulo = titulo;
    this.apoio = apoio;
    this.respostas = List.copyOf(respostas);
  }

  /**
   * Um aviso só para vários itens. Responder por todos só vale com a resposta que serve para cada
   * um: "já fiz" não aparece se algum ainda vai começar.
   *
   * @param titulo de que itens se trata
   * @param horas a hora de cada um
   */
  public static Conversa deVarios(Texto titulo, List<Texto> horas, List<Conversa> conversas) {
    var respostas = new ArrayList<Resposta>();
    if (todasTem(conversas, Acao.FEITO))
      respostas.add(Resposta.que(Frase.JA_FIZ_TUDO, Acao.FEITO));
    if (todasTem(conversas, Acao.COMBINADO))
      respostas.add(Resposta.que(Frase.COMBINADO, Acao.COMBINADO));
    respostas.add(Resposta.que(Frase.UMA_DE_CADA_VEZ, Acao.UMA_POR_VEZ));
    return new Conversa(titulo, Texto.junto(horas), respostas);
  }

  private static boolean todasTem(List<Conversa> conversas, Acao acao) {
    return conversas.stream()
        .allMatch(
            conversa ->
                conversa.respostas.stream()
                    .anyMatch(
                        resposta ->
                            resposta.acao() == acao
                                && resposta.proximo().isEmpty()
                                && !resposta.temRegra()));
  }

  /**
   * A mesma conversa, com as regras da pessoa.
   *
   * @param regra o que fazer com um botão: deixar, abrir a regra antes ou tirar
   */
  public Conversa sob(Function<Resposta, Porta> regra) {
    return new Conversa(
        titulo,
        apoio,
        respostas.stream()
            .filter(resposta -> regra.apply(resposta) != Porta.FECHADA)
            .map(
                resposta ->
                    regra.apply(resposta) == Porta.COM_REGRA ? resposta.comRegra() : resposta)
            .collect(Collectors.toList()));
  }

  public Texto titulo() {
    return titulo;
  }

  public Texto apoio() {
    return apoio;
  }

  public List<Resposta> respostas() {
    return respostas;
  }
}

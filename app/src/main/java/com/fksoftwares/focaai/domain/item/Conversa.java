package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Texto;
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

package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Uma pergunta por vez. Imutável, para poder voltar atrás sem efeito colateral. */
public final class Reflexao {
  private final Caminho caminho;
  private final List<Resposta> respostas;
  private final boolean pulada;

  private Reflexao(Caminho caminho, List<Resposta> respostas, boolean pulada) {
    this.caminho = caminho;
    this.respostas = List.copyOf(respostas);
    this.pulada = pulada;
  }

  public static Reflexao sobre(Caminho caminho) {
    return new Reflexao(caminho, List.of(), false);
  }

  public Reflexao responder(Resposta resposta) {
    exigir(!terminou(), Frase.ERRO_SEM_PERGUNTAS);
    var novas = new ArrayList<>(respostas);
    novas.add(resposta);
    return new Reflexao(caminho, novas, false);
  }

  public Reflexao pular() {
    return new Reflexao(caminho, respostas, true);
  }

  /** O número da pergunta, a partir de zero. */
  public Optional<Integer> perguntaAtual() {
    return terminou() ? Optional.empty() : Optional.of(respostas.size());
  }

  public boolean terminou() {
    return pulada || respostas.size() == caminho.perguntas();
  }

  /** Só é verdade quando a própria pessoa disse que esperar não traz problema. */
  public boolean podeEsperar() {
    int indice = caminho.perguntaSobreEsperar();
    return respostas.size() > indice && respostas.get(indice) == Resposta.NAO;
  }

  public Caminho caminho() {
    return caminho;
  }

  public int respondidas() {
    return respostas.size();
  }
}

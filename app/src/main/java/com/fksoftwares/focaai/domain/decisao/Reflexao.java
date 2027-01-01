package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Uma pergunta por vez. Imutável, para poder voltar atrás sem efeito colateral. */
public final class Reflexao {
  private final Dilema dilema;
  private final List<Alternativa> respostas;

  private Reflexao(Dilema dilema, List<Alternativa> respostas) {
    this.dilema = Objects.requireNonNull(dilema);
    this.respostas = List.copyOf(respostas);
  }

  public static Reflexao sobre(Dilema dilema) {
    return new Reflexao(dilema, List.of());
  }

  public static Reflexao reconstituir(Dilema dilema, List<Alternativa> respostas) {
    return new Reflexao(dilema, respostas);
  }

  public Reflexao responder(Alternativa resposta) {
    var pergunta = perguntaAtual();
    exigir(
        pergunta.filter(atual -> atual.alternativas().contains(resposta)).isPresent(),
        Frase.ERRO_SEM_PERGUNTAS);
    var novas = new ArrayList<>(respostas);
    novas.add(resposta);
    return new Reflexao(dilema, novas);
  }

  /** Desfaz a última resposta. */
  public Reflexao voltar() {
    return respostas.isEmpty()
        ? this
        : new Reflexao(dilema, respostas.subList(0, respostas.size() - 1));
  }

  public Optional<Pergunta> perguntaAtual() {
    return terminou() ? Optional.empty() : Optional.of(roteiro().get(respostas.size()));
  }

  /** Quem não está bem não precisa responder mais nada. */
  public boolean terminou() {
    return naoEstaBem() || respostas.size() == roteiro().size();
  }

  public boolean naoEstaBem() {
    return tem(Alternativa.NAO_ESTOU_BEM);
  }

  /** Com a emoção alta, boa ou ruim, a pausa vem antes de qualquer regra. */
  public boolean pedePausa() {
    return tem(Alternativa.RAIVA) || tem(Alternativa.EMPOLGACAO);
  }

  public int numeroDaPergunta() {
    return respostas.size() + 1;
  }

  public int quantasPerguntas() {
    return roteiro().size();
  }

  /** O preço cheio só interessa a quem está com pressa por causa da promoção. */
  private List<Pergunta> roteiro() {
    var perguntas = new ArrayList<>(dilema.caminho().perguntas());
    if (tem(Alternativa.ACABA_A_PROMOCAO))
      perguntas.add(perguntas.indexOf(Pergunta.SE_ESPERAR) + 1, Pergunta.PRECO_CHEIO);
    return perguntas;
  }

  /** O que a pessoa contou e pesa contra, nas palavras do app. */
  public List<Texto> contra() {
    return motivos(Peso.CONTRA, Peso.GRAVE);
  }

  public List<Texto> aFavor() {
    return motivos(Peso.A_FAVOR);
  }

  private List<Texto> motivos(Peso... pesos) {
    return respostas.stream()
        .filter(resposta -> List.of(pesos).contains(resposta.peso()))
        .map(resposta -> resposta.motivo().texto())
        .collect(Collectors.toList());
  }

  boolean tem(Alternativa resposta) {
    return respostas.contains(resposta);
  }

  public Dilema dilema() {
    return dilema;
  }

  public List<Alternativa> respostas() {
    return respostas;
  }
}

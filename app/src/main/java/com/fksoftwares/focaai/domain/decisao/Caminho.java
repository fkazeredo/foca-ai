package com.fksoftwares.focaai.domain.decisao;

import java.util.List;

/** Situação que pede uma pausa, com as perguntas que ajudam a enxergar melhor. */
public enum Caminho {
  COMPRAR(
      "Quero comprar algo",
      "Afaste-se do produto ou feche a loja por um instante.",
      List.of(
          "Você já queria isso antes de ver o produto?",
          "Você já tem algo que resolve?",
          "Esperar até amanhã traz algum problema de verdade?",
          "Compraria sem a promoção?"),
      2),
  GASTAR_MAIS(
      "Quero gastar mais do que combinei",
      "Guarde o cartão por um instante.",
      List.of(
          "Isso estava no que você combinou antes de sair?",
          "O dinheiro da volta continua guardado?",
          "Parar por aqui traz algum problema de verdade?"),
      2),
  AGIR_POR_EMOCAO(
      "Estou agindo por emoção",
      "Pare e dê um passo para trás.",
      List.of(
          "Você consegue se afastar um pouco?",
          "Esperar uma hora traz algum problema de verdade?",
          "Amanhã você faria a mesma escolha?"),
      1),
  REVER_COMBINADO(
      "Quero mudar algo que decidi",
      "Releia o que você decidiu quando estava tranquilo.",
      List.of(
          "Mudou alguma coisa importante desde então?",
          "Manter a decisão por hoje traz algum problema de verdade?",
          "Você quer isso ou alguém está pressionando?"),
      1);

  private final String nome;
  private final String orientacao;
  private final List<String> perguntas;
  private final int perguntaSobreEsperar;

  Caminho(String nome, String orientacao, List<String> perguntas, int perguntaSobreEsperar) {
    this.nome = nome;
    this.orientacao = orientacao;
    this.perguntas = perguntas;
    this.perguntaSobreEsperar = perguntaSobreEsperar;
  }

  public String nome() {
    return nome;
  }

  public String orientacao() {
    return orientacao;
  }

  public List<String> perguntas() {
    return perguntas;
  }

  int perguntaSobreEsperar() {
    return perguntaSobreEsperar;
  }
}

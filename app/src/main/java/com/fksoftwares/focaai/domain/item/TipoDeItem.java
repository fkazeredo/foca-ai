package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.ModoDeAviso;

/** O que muda de um tipo para outro: os campos, a pergunta e o que o app oferece na hora. */
public enum TipoDeItem {
  TAREFA(Grupo.FAZER, "Tarefa", "Fiz", "Tem etapas e abre o foco quando você começa."),
  COMPROMISSO(Grupo.IR, "Compromisso", "Já fui", "Avisa a hora de se arrumar e de sair."),
  MARCO(Grupo.IR, "Marco do dia", "Feito", "Um ponto fixo do dia. Outras coisas podem vir depois dele."),
  LEMBRETE(Grupo.LEMBRAR, "Lembrete", "Já fiz", "Algo rápido. O app volta para saber se deu certo."),
  CONTA(Grupo.LEMBRAR, "Conta", "Paguei", "Avisa na véspera e no dia, até você resolver."),
  REMEDIO(Grupo.CUIDAR, "Remédio", "Confirmar", "Pede sua confirmação e guarda a hora."),
  LISTA(Grupo.GUARDAR, "Lista", "Pronto", "Itens para conferir. Aparece quando você sai."),
  DESEJO(Grupo.GUARDAR, "Desejo", "Decidi comprar", "Espera um tempo e pergunta se ainda faz sentido.");

  private final Grupo grupo;
  private final String nome;
  private final String verbo;
  private final String explicacao;

  TipoDeItem(Grupo grupo, String nome, String verbo, String explicacao) {
    this.grupo = grupo;
    this.nome = nome;
    this.verbo = verbo;
    this.explicacao = explicacao;
  }

  public Grupo grupo() {
    return grupo;
  }

  public String nome() {
    return nome;
  }

  /** O texto do botão que conclui. */
  public String verbo() {
    return verbo;
  }

  public String explicacao() {
    return explicacao;
  }

  public boolean aceitaFoco() {
    return this == TAREFA;
  }

  /** Só o que depende de começar recebe sugestões para destravar. */
  public boolean aceitaAjuda() {
    return this == TAREFA || this == LEMBRETE;
  }

  public boolean temEtapas() {
    return this == TAREFA || this == LISTA;
  }

  public boolean ocupaTempo() {
    return this == COMPROMISSO || this == MARCO;
  }

  /** Um compromisso passa sozinho; o resto espera uma resposta. */
  public boolean pedeResposta() {
    return this != COMPROMISSO && this != LISTA;
  }

  ModoDeAviso avisoInicial() {
    if (this == LISTA) return ModoDeAviso.SILENCIO;
    return this == MARCO || this == DESEJO ? ModoDeAviso.PUSH : ModoDeAviso.OS_DOIS;
  }
}

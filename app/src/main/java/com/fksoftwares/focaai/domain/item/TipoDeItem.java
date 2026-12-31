package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import java.util.EnumSet;
import java.util.Set;

/** O que muda de um tipo para outro: os campos, a pergunta e o que o app oferece na hora. */
public enum TipoDeItem {
  TAREFA(Grupo.FAZER),
  HABITO(Grupo.FAZER),
  COMPROMISSO(Grupo.AGENDA),
  MARCO(Grupo.AGENDA),
  DATA_ESPECIAL(Grupo.AGENDA),
  LEMBRETE(Grupo.LEMBRAR),
  CONTA(Grupo.LEMBRAR),
  ESPERANDO(Grupo.LEMBRAR),
  REMEDIO(Grupo.CUIDAR),
  CUIDADO(Grupo.CUIDAR),
  SONO(Grupo.CUIDAR),
  LAZER(Grupo.CUIDAR),
  LISTA(Grupo.PARA_DEPOIS),
  DESEJO(Grupo.PARA_DEPOIS),
  IDEIA(Grupo.PARA_DEPOIS);

  private static final Set<TipoDeItem> GUARDADOS = EnumSet.of(LISTA, IDEIA);
  private static final Set<TipoDeItem> PASSAM_SOZINHOS =
      EnumSet.of(COMPROMISSO, CUIDADO, SONO, LAZER, LISTA, IDEIA);
  private static final Set<TipoDeItem> COM_HORA =
      EnumSet.of(COMPROMISSO, MARCO, REMEDIO, CUIDADO, SONO, LAZER);
  private static final Set<TipoDeItem> COM_DIA =
      EnumSet.of(HABITO, DATA_ESPECIAL, CONTA, ESPERANDO, DESEJO);
  private static final Set<TipoDeItem> FORA_DE_ROTINA =
      EnumSet.of(DATA_ESPECIAL, CONTA, ESPERANDO, LISTA, DESEJO, IDEIA);
  private static final Set<TipoDeItem> SO_NOTIFICACAO =
      EnumSet.of(HABITO, MARCO, DATA_ESPECIAL, ESPERANDO, CUIDADO, DESEJO);

  private final Grupo grupo;

  TipoDeItem(Grupo grupo) {
    this.grupo = grupo;
  }

  public Grupo grupo() {
    return grupo;
  }

  public boolean aceitaFoco() {
    return this == TAREFA;
  }

  /** Só o que depende de começar recebe sugestões para destravar. */
  public boolean aceitaAjuda() {
    return this == TAREFA || this == LEMBRETE || this == HABITO;
  }

  public boolean temEtapas() {
    return this == TAREFA || this == LISTA;
  }

  public boolean ocupaTempo() {
    return this == COMPROMISSO || this == MARCO;
  }

  /** O que passou e já não faz sentido confirmar não fica pendente. */
  public boolean pedeResposta() {
    return !PASSAM_SOZINHOS.contains(this);
  }

  public boolean exigeHora() {
    return COM_HORA.contains(this);
  }

  boolean exigeDia() {
    return COM_DIA.contains(this);
  }

  public boolean cabeEmRotina() {
    return !FORA_DE_ROTINA.contains(this);
  }

  /** Quem está com o tempo livre precisa parar por causa dele. */
  public boolean interrompeOTempoLivre() {
    return cabeEmRotina() && this != CUIDADO && this != LAZER;
  }

  /** Chega mesmo durante um compromisso. O resto espera ele acabar. */
  public boolean naoEspera() {
    return ocupaTempo() || this == REMEDIO;
  }

  /** Só fica anotado: não tem hora nem aviso. */
  public boolean ficaGuardado() {
    return GUARDADOS.contains(this);
  }

  ModoDeAviso avisoInicial() {
    if (ficaGuardado()) return ModoDeAviso.SILENCIO;
    return SO_NOTIFICACAO.contains(this) ? ModoDeAviso.PUSH : ModoDeAviso.OS_DOIS;
  }
}

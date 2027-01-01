package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.regra.Momento;
import java.util.EnumSet;
import java.util.Optional;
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
  ACORDAR(Grupo.CUIDAR),
  SONO(Grupo.CUIDAR),
  LAZER(Grupo.CUIDAR),
  LISTA(Grupo.PARA_DEPOIS),
  DESEJO(Grupo.PARA_DEPOIS),
  IDEIA(Grupo.PARA_DEPOIS);

  private static final Set<TipoDeItem> GUARDADOS = EnumSet.of(LISTA, IDEIA);
  private static final Set<TipoDeItem> PASSAM_SOZINHOS =
      EnumSet.of(COMPROMISSO, CUIDADO, ACORDAR, SONO, LAZER, LISTA, IDEIA);
  private static final Set<TipoDeItem> COM_HORA =
      EnumSet.of(COMPROMISSO, MARCO, REMEDIO, CUIDADO, ACORDAR, SONO, LAZER);
  private static final Set<TipoDeItem> COM_DIA =
      EnumSet.of(HABITO, DATA_ESPECIAL, CONTA, ESPERANDO, DESEJO);
  private static final Set<TipoDeItem> FORA_DE_ROTINA =
      EnumSet.of(DATA_ESPECIAL, CONTA, ESPERANDO, LISTA, DESEJO, IDEIA);

  /** Têm um dia, e quem decide com quantos dias avisar é a pessoa. */
  private static final Set<TipoDeItem> COM_DIAS_DE_AVISO =
      EnumSet.of(CONTA, DATA_ESPECIAL, ESPERANDO);

  private static final Set<TipoDeItem> SEM_AVISO_ANTES = EnumSet.of(MARCO, CUIDADO, ACORDAR);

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

  /** Só o que depende de começar recebe sugestões para começar. */
  public boolean aceitaAjuda() {
    return this == TAREFA || this == LEMBRETE || this == HABITO;
  }

  public boolean temEtapas() {
    return this == TAREFA || this == LISTA;
  }

  public boolean ocupaTempo() {
    return this == COMPROMISSO || this == MARCO;
  }

  /** Com duração, o difícil é terminar: é para essa hora que o app avisa antes. */
  public boolean temHoraDeParar() {
    return this == LAZER;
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

  /** Pergunta mesmo durante um compromisso. O resto espera ele acabar. */
  public boolean naoEspera() {
    return ocupaTempo() || this == REMEDIO || this == ACORDAR;
  }

  /** Só fica anotado: não tem hora nem aviso. */
  public boolean ficaGuardado() {
    return GUARDADOS.contains(this);
  }

  /** Na hora tocam a notificação e o alarme. Um desejo, uma lista ou uma ideia podem esperar. */
  public boolean tocaNaHora() {
    return cabeEmRotina() || avisaComDias();
  }

  /** O aviso antes conta em dias, e não em minutos. */
  public boolean avisaComDias() {
    return COM_DIAS_DE_AVISO.contains(this);
  }

  /** Outras coisas podem ficar para depois dele. */
  public boolean serveDeMarco() {
    return this == MARCO || this == ACORDAR;
  }

  /** O impulso por trás de uma resposta. Remédio nunca entra: adiar ou pular não é impulso. */
  public Optional<Momento> impulso(Acao acao) {
    switch (acao) {
      case EM_10_MIN:
        if (this == LAZER) return Optional.of(Momento.LAZER);
        if (this == SONO) return Optional.of(Momento.DORMIR);
        return adiamento();
      case EM_30_MIN:
      case MAIS_TARDE:
      case AMANHA:
        return adiamento();
      case PULAR:
      case SOLTAR:
        return aceitaAjuda() || this == COMPROMISSO
            ? Optional.of(Momento.DESISTIR)
            : Optional.empty();
      default:
        return Optional.empty();
    }
  }

  private Optional<Momento> adiamento() {
    return aceitaAjuda() ? Optional.of(Momento.ADIAR) : Optional.empty();
  }

  /** O que é do dia a dia nasce só com o toque da hora. Quem quiser mais, liga no item. */
  public Antecedencia antecedenciaInicial(Antecedencia preferida) {
    if (avisaComDias())
      return this == ESPERANDO ? Antecedencia.nenhuma() : Antecedencia.emDias(1, 0);
    return tocaNaHora() && !SEM_AVISO_ANTES.contains(this)
        ? preferida
        : Antecedencia.nenhuma();
  }
}

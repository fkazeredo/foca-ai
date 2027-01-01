package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.dia.ProximaAcao;
import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.preferencia.Silencio;
import com.fksoftwares.focaai.domain.regra.Sugestao;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Resposta para "o que eu faço agora, o que vem depois e quanto tempo eu tenho?". */
public final class Hoje {
  private final LocalDateTime agora;
  private final Dia dia;
  private final List<Dia> dias;
  private final Optional<ProximaAcao> proximaAcao;
  private final Optional<SessaoDeFoco> sessao;
  private final boolean naRua;
  private final Optional<DecisaoEmPauta> decisao;
  private final boolean poucaEnergia;
  private final Optional<Sugestao> sugestao;
  private final List<Item> deAntes;
  private final List<Rotina> desligadas;
  private final List<String> remediosEmFalta;
  private final List<Sobreposicao> sobreposicoes;
  private final Optional<Silencio> silencio;

  public Hoje(
      LocalDateTime agora,
      Dia dia,
      List<Dia> dias,
      Optional<ProximaAcao> proximaAcao,
      Optional<SessaoDeFoco> sessao,
      boolean naRua,
      Optional<DecisaoEmPauta> decisao,
      boolean poucaEnergia,
      Optional<Sugestao> sugestao,
      List<Item> deAntes,
      List<Rotina> desligadas,
      List<String> remediosEmFalta,
      List<Sobreposicao> sobreposicoes,
      Optional<Silencio> silencio) {
    this.agora = agora;
    this.dia = dia;
    this.dias = dias;
    this.proximaAcao = proximaAcao;
    this.sessao = sessao;
    this.naRua = naRua;
    this.decisao = decisao;
    this.poucaEnergia = poucaEnergia;
    this.sugestao = sugestao;
    this.deAntes = deAntes;
    this.desligadas = desligadas;
    this.remediosEmFalta = remediosEmFalta;
    this.sobreposicoes = sobreposicoes;
    this.silencio = silencio;
  }

  public LocalDateTime agora() {
    return agora;
  }

  public Dia dia() {
    return dia;
  }

  /** De ontem até as próximas semanas, para passar de um dia ao outro. O de hoje é {@link #dia()}. */
  public List<Dia> dias() {
    return dias;
  }

  /** Tudo o que está em aberto amanhã, das rotinas e de fora delas. */
  public List<ItemDoDia> amanha() {
    return dias.stream()
        .filter(outro -> outro.data().equals(dia.data().plusDays(1)))
        .flatMap(outro -> outro.itens().stream())
        .filter(ItemDoDia::aberto)
        .collect(Collectors.toList());
  }

  /**
   * O que tem hora hoje, feito ou não. Fica de fora o que já está no cartão do alto. Da noite
   * anterior, entra só o que ainda espera resposta: o que foi respondido está em ontem.
   */
  public List<ItemDoDia> naLinhaDoTempo() {
    var semResposta = faltaConfirmar();
    return dia.comHora().stream()
        .filter(item -> !noCartao(item))
        .filter(
            item ->
                item.dia().equals(dia.data()) || semResposta.contains(item))
        .filter(item -> item.aberto() || !poucaEnergia)
        .collect(Collectors.toList());
  }

  /** Com pouca energia, só o que importa. */
  public List<ItemDoDia> semHora() {
    return dia.semHora().stream()
        .filter(item -> !noCartao(item))
        .filter(item -> !poucaEnergia || (item.aberto() && item.relevancia().importa()))
        .collect(Collectors.toList());
  }

  private boolean noCartao(ItemDoDia item) {
    return sessao.isEmpty() && proximaAcao.filter(acao -> acao.item() == item).isPresent();
  }

  /** O próximo horário de um remédio que falta comprar. Vazio quando hoje ele não tem outro. */
  public Optional<ItemDoDia> horaDoRemedio(String nome) {
    return naLinhaDoTempo().stream()
        .filter(item -> item.aberto() && item.tipo() == TipoDeItem.REMEDIO)
        .filter(item -> item.titulo().equalsIgnoreCase(nome))
        .findFirst();
  }

  public List<ItemDoDia> faltaConfirmar() {
    return dia.faltaConfirmar(agora);
  }

  /** O que é da noite anterior aparece só no cartão do alto: a lista é a do dia que começou. */
  public List<ItemDoDia> daquiParaFrente() {
    return dia.daquiParaFrente(agora).stream()
        .filter(item -> item.dia().equals(dia.data()))
        .collect(Collectors.toList());
  }

  public Optional<LocalDateTime> livreAte() {
    return dia.livreAte(agora);
  }

  public Optional<ProximaAcao> proximaAcao() {
    return proximaAcao;
  }

  public Optional<SessaoDeFoco> sessao() {
    return sessao;
  }

  public boolean naRua() {
    return naRua;
  }

  /** Uma por vez, mesmo que haja mais esperando resposta. */
  public Optional<DecisaoEmPauta> decisao() {
    return decisao;
  }

  /** A pessoa avisou que hoje tem pouca energia: só o essencial aparece. */
  public boolean poucaEnergia() {
    return poucaEnergia;
  }

  public Optional<Sugestao> sugestao() {
    return sugestao;
  }

  /** De dias anteriores, ainda sem resposta. */
  public List<Item> deAntes() {
    return deAntes;
  }

  public List<Rotina> desligadas() {
    return desligadas;
  }

  /** O que a pessoa marcou que precisa comprar. */
  public List<String> remediosEmFalta() {
    return remediosEmFalta;
  }

  /** O que bate na mesma hora hoje e nos próximos dias. */
  public List<Sobreposicao> sobreposicoes() {
    return sobreposicoes;
  }

  /** O Não perturbe, enquanto está valendo. */
  public Optional<Silencio> silencio() {
    return silencio;
  }
}

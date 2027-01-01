package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.dia.ProximaAcao;
import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.estoque.Previsao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Item;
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
  private final Dia amanha;
  private final Optional<ProximaAcao> proximaAcao;
  private final Optional<SessaoDeFoco> sessao;
  private final boolean naRua;
  private final Optional<DecisaoEmPauta> decisao;
  private final boolean poucaEnergia;
  private final Optional<Sugestao> sugestao;
  private final List<Item> deAntes;
  private final List<Rotina> desligadas;
  private final List<Previsao> acabando;
  private final List<Sobreposicao> sobreposicoes;

  public Hoje(
      LocalDateTime agora,
      Dia dia,
      Dia amanha,
      Optional<ProximaAcao> proximaAcao,
      Optional<SessaoDeFoco> sessao,
      boolean naRua,
      Optional<DecisaoEmPauta> decisao,
      boolean poucaEnergia,
      Optional<Sugestao> sugestao,
      List<Item> deAntes,
      List<Rotina> desligadas,
      List<Previsao> acabando,
      List<Sobreposicao> sobreposicoes) {
    this.agora = agora;
    this.dia = dia;
    this.amanha = amanha;
    this.proximaAcao = proximaAcao;
    this.sessao = sessao;
    this.naRua = naRua;
    this.decisao = decisao;
    this.poucaEnergia = poucaEnergia;
    this.sugestao = sugestao;
    this.deAntes = deAntes;
    this.desligadas = desligadas;
    this.acabando = acabando;
    this.sobreposicoes = sobreposicoes;
  }

  public LocalDateTime agora() {
    return agora;
  }

  public Dia dia() {
    return dia;
  }

  /** Tudo o que está em aberto amanhã, das rotinas e de fora delas. */
  public List<ItemDoDia> amanha() {
    return amanha.itens().stream()
        .filter(ItemDoDia::aberto)
        .collect(Collectors.toList());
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

  /** Os remédios que já pedem reposição. */
  public List<Previsao> acabando() {
    return acabando;
  }

  /** O que bate na mesma hora hoje e nos próximos dias. */
  public List<Sobreposicao> sobreposicoes() {
    return sobreposicoes;
  }
}

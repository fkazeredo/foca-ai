package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.dia.ProximaAcao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Item;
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
  private final boolean essencial;
  private final List<Item> deAntes;
  private final List<Rotina> desligadas;

  public Hoje(
      LocalDateTime agora,
      Dia dia,
      Dia amanha,
      Optional<ProximaAcao> proximaAcao,
      Optional<SessaoDeFoco> sessao,
      boolean naRua,
      Optional<DecisaoEmPauta> decisao,
      boolean essencial,
      List<Item> deAntes,
      List<Rotina> desligadas) {
    this.agora = agora;
    this.dia = dia;
    this.amanha = amanha;
    this.proximaAcao = proximaAcao;
    this.sessao = sessao;
    this.naRua = naRua;
    this.decisao = decisao;
    this.essencial = essencial;
    this.deAntes = deAntes;
    this.desligadas = desligadas;
  }

  public LocalDateTime agora() {
    return agora;
  }

  public Dia dia() {
    return dia;
  }

  /** Só o que foi marcado para amanhã; o que a rotina repete fica de fora. */
  public List<ItemDoDia> amanha() {
    return amanha.itens().stream()
        .filter(item -> item.aberto() && item.item().plano().rotina().isEmpty())
        .collect(Collectors.toList());
  }

  public List<ItemDoDia> faltaConfirmar() {
    return dia.faltaConfirmar(agora);
  }

  public List<ItemDoDia> daquiParaFrente() {
    return dia.daquiParaFrente(agora);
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

  public boolean essencial() {
    return essencial;
  }

  /** De dias anteriores, ainda sem resposta. */
  public List<Item> deAntes() {
    return deAntes;
  }

  public List<Rotina> desligadas() {
    return desligadas;
  }
}

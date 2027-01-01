package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.Resolucao;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Ritmo;
import com.fksoftwares.focaai.domain.saida.Saida;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Tudo que pode gerar aviso, reunido para a programação. */
public final class Fontes {
  final List<Item> itens;
  final Rotinas rotinas;
  final Optional<SessaoDeFoco> sessao;
  final Optional<Saida> saida;
  final List<Decisao> decisoes;
  final Ritmo ritmo;

  /** Nomes, na ordem em que a pessoa marcou. */
  final List<String> remediosEmFalta;

  final List<Resolucao> resolucoes;

  private Fontes(
      List<Item> itens,
      Rotinas rotinas,
      Optional<SessaoDeFoco> sessao,
      Optional<Saida> saida,
      List<Decisao> decisoes,
      Ritmo ritmo,
      List<String> remediosEmFalta,
      List<Resolucao> resolucoes) {
    this.itens = List.copyOf(itens);
    this.rotinas = rotinas;
    this.sessao = sessao;
    this.saida = saida;
    this.decisoes = List.copyOf(decisoes);
    this.ritmo = ritmo;
    this.remediosEmFalta = List.copyOf(remediosEmFalta);
    this.resolucoes = List.copyOf(resolucoes);
  }

  public static Fontes de(List<Item> itens, Rotinas rotinas) {
    return new Fontes(
        itens, rotinas, Optional.empty(), Optional.empty(), List.of(), Ritmo.padrao(), List.of(), List.of());
  }

  public Fontes comSessao(Optional<SessaoDeFoco> aberta) {
    return new Fontes(itens, rotinas, aberta, saida, decisoes, ritmo, remediosEmFalta, resolucoes);
  }

  public Fontes comSaida(Optional<Saida> aberta) {
    return new Fontes(itens, rotinas, sessao, aberta, decisoes, ritmo, remediosEmFalta, resolucoes);
  }

  public Fontes comDecisoes(List<Decisao> todas) {
    return new Fontes(itens, rotinas, sessao, saida, todas, ritmo, remediosEmFalta, resolucoes);
  }

  public Fontes noRitmo(Ritmo novo) {
    return new Fontes(itens, rotinas, sessao, saida, decisoes, novo, remediosEmFalta, resolucoes);
  }

  public Fontes faltando(List<String> remedios) {
    return new Fontes(itens, rotinas, sessao, saida, decisoes, ritmo, remedios, resolucoes);
  }

  public Fontes resolvendo(List<Resolucao> decididas) {
    return new Fontes(
        itens, rotinas, sessao, saida, decisoes, ritmo, remediosEmFalta, decididas);
  }

  Dia dia(LocalDate data) {
    return new Dia(data, itens, rotinas);
  }

  boolean emFoco(Item item) {
    return sessao.flatMap(aberta -> aberta.alvo().item()).filter(item.id()::equals).isPresent();
  }
}

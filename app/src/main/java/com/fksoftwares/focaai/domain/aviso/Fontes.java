package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.estoque.AvisoDeEstoque;
import com.fksoftwares.focaai.domain.estoque.Previsao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Ritmo;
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
  final List<Previsao> estoques;
  final AvisoDeEstoque avisoDeEstoque;

  private Fontes(
      List<Item> itens,
      Rotinas rotinas,
      Optional<SessaoDeFoco> sessao,
      Optional<Saida> saida,
      List<Decisao> decisoes,
      Ritmo ritmo,
      List<Previsao> estoques,
      AvisoDeEstoque avisoDeEstoque) {
    this.itens = List.copyOf(itens);
    this.rotinas = rotinas;
    this.sessao = sessao;
    this.saida = saida;
    this.decisoes = List.copyOf(decisoes);
    this.ritmo = ritmo;
    this.estoques = List.copyOf(estoques);
    this.avisoDeEstoque = avisoDeEstoque;
  }

  public static Fontes de(List<Item> itens, Rotinas rotinas) {
    return new Fontes(
        itens, rotinas, Optional.empty(), Optional.empty(), List.of(), Ritmo.padrao(), List.of(),
        AvisoDeEstoque.padrao());
  }

  public Fontes comSessao(Optional<SessaoDeFoco> aberta) {
    return new Fontes(
        itens, rotinas, aberta, saida, decisoes, ritmo, estoques, avisoDeEstoque);
  }

  public Fontes comSaida(Optional<Saida> aberta) {
    return new Fontes(
        itens, rotinas, sessao, aberta, decisoes, ritmo, estoques, avisoDeEstoque);
  }

  public Fontes comDecisoes(List<Decisao> todas) {
    return new Fontes(
        itens, rotinas, sessao, saida, todas, ritmo, estoques, avisoDeEstoque);
  }

  public Fontes noRitmo(Ritmo novo) {
    return new Fontes(
        itens, rotinas, sessao, saida, decisoes, novo, estoques, avisoDeEstoque);
  }

  public Fontes comEstoques(List<Previsao> previsoes, AvisoDeEstoque quando) {
    return new Fontes(itens, rotinas, sessao, saida, decisoes, ritmo, previsoes, quando);
  }

  boolean emFoco(Item item) {
    return sessao.flatMap(aberta -> aberta.alvo().item()).filter(item.id()::equals).isPresent();
  }
}

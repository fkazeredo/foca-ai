package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.saida.Saida;
import java.util.List;
import java.util.Optional;

/** Tudo que pode gerar aviso, reunido para a programação. */
public final class Fontes {
  final List<Item> itens;
  final Rotinas rotinas;
  final Optional<SessaoDeFoco> sessao;
  final Optional<Saida> saida;
  final boolean dicas;

  private Fontes(
      List<Item> itens,
      Rotinas rotinas,
      Optional<SessaoDeFoco> sessao,
      Optional<Saida> saida,
      boolean dicas) {
    this.itens = List.copyOf(itens);
    this.rotinas = rotinas;
    this.sessao = sessao;
    this.saida = saida;
    this.dicas = dicas;
  }

  public static Fontes de(List<Item> itens, Rotinas rotinas) {
    return new Fontes(itens, rotinas, Optional.empty(), Optional.empty(), false);
  }

  public Fontes comSessao(Optional<SessaoDeFoco> aberta) {
    return new Fontes(itens, rotinas, aberta, saida, dicas);
  }

  public Fontes comSaida(Optional<Saida> aberta) {
    return new Fontes(itens, rotinas, sessao, aberta, dicas);
  }

  public Fontes comDicas(boolean ligadas) {
    return new Fontes(itens, rotinas, sessao, saida, ligadas);
  }

  boolean emFoco(Item item) {
    return sessao.flatMap(aberta -> aberta.alvo().item()).filter(item.id()::equals).isPresent();
  }
}

package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.Resolucao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Ritmo;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

  /** Quando o Não perturbe termina, se tem hora para isso. */
  final Optional<LocalDateTime> fimDoSilencio;

  private Fontes(
      List<Item> itens,
      Rotinas rotinas,
      Optional<SessaoDeFoco> sessao,
      Optional<Saida> saida,
      List<Decisao> decisoes,
      Ritmo ritmo,
      List<String> remediosEmFalta,
      List<Resolucao> resolucoes,
      Optional<LocalDateTime> fimDoSilencio) {
    this.itens = List.copyOf(itens);
    this.rotinas = rotinas;
    this.sessao = sessao;
    this.saida = saida;
    this.decisoes = List.copyOf(decisoes);
    this.ritmo = ritmo;
    this.remediosEmFalta = List.copyOf(remediosEmFalta);
    this.resolucoes = List.copyOf(resolucoes);
    this.fimDoSilencio = fimDoSilencio;
  }

  public static Fontes de(List<Item> itens, Rotinas rotinas) {
    return new Fontes(
        itens, rotinas, Optional.empty(), Optional.empty(), List.of(), Ritmo.padrao(), List.of(), List.of(), Optional.empty());
  }

  public Fontes comSessao(Optional<SessaoDeFoco> aberta) {
    return new Fontes(itens, rotinas, aberta, saida, decisoes, ritmo, remediosEmFalta, resolucoes, fimDoSilencio);
  }

  public Fontes comSaida(Optional<Saida> aberta) {
    return new Fontes(itens, rotinas, sessao, aberta, decisoes, ritmo, remediosEmFalta, resolucoes, fimDoSilencio);
  }

  public Fontes comDecisoes(List<Decisao> todas) {
    return new Fontes(itens, rotinas, sessao, saida, todas, ritmo, remediosEmFalta, resolucoes, fimDoSilencio);
  }

  public Fontes noRitmo(Ritmo novo) {
    return new Fontes(itens, rotinas, sessao, saida, decisoes, novo, remediosEmFalta, resolucoes, fimDoSilencio);
  }

  public Fontes faltando(List<String> remedios) {
    return new Fontes(itens, rotinas, sessao, saida, decisoes, ritmo, remedios, resolucoes, fimDoSilencio);
  }

  public Fontes resolvendo(List<Resolucao> decididas) {
    return new Fontes(
        itens, rotinas, sessao, saida, decisoes, ritmo, remediosEmFalta, decididas, fimDoSilencio);
  }

  public Fontes caladasAte(Optional<LocalDateTime> fim) {
    return new Fontes(
        itens, rotinas, sessao, saida, decisoes, ritmo, remediosEmFalta, resolucoes, fim);
  }

  Dia dia(LocalDate data) {
    return new Dia(data, itens, rotinas);
  }

  boolean emFoco(Item item) {
    return sessao.flatMap(aberta -> aberta.alvo().item()).filter(item.id()::equals).isPresent();
  }
}

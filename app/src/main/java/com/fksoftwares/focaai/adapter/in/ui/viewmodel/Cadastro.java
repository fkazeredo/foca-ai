package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.estoque.Estoque;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.item.Dose;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.Vocabulario;
import com.fksoftwares.focaai.domain.preferencia.Preferencias;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Ritmo;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/** O que a tela de anotar precisa saber antes de abrir. */
public final class Cadastro {
  private static final int MAXIMO_DE_MARCOS = 2;

  /** Nulo quando é uma anotação nova. */
  public final Item item;

  public final List<Rotina> rotinas;

  /** Os próximos pontos fixos de hoje, para dizer "depois de". */
  public final List<ItemDoDia> marcos;

  /** A técnica que vale para a tarefa sem uma própria. */
  public final MetodoDeFoco metodoPadrao;

  /** Com quanto tempo antes o item novo já nasce avisando. */
  public final Antecedencia antecedenciaPadrao;

  public final Ritmo ritmo;

  /** Reconhece tipo, dia e hora enquanto a pessoa escreve. */
  public final Vocabulario vocabulario;

  private final List<Item> itens;
  private final List<Estoque> estoques;

  Cadastro(
      Item item,
      List<Item> itens,
      List<Estoque> estoques,
      List<Rotina> rotinas,
      Hoje hoje,
      Preferencias preferencias,
      Vocabulario vocabulario) {
    this.vocabulario = vocabulario;
    this.itens = itens;
    this.estoques = estoques;
    this.metodoPadrao = preferencias.metodo();
    this.antecedenciaPadrao = preferencias.antecedencia();
    this.ritmo = preferencias.ritmo();
    this.item = item;
    this.rotinas = rotinas;
    this.marcos =
        hoje.daquiParaFrente().stream()
            .filter(marco -> marco.tipo().serveDeMarco())
            .filter(marco -> marco.comeca().orElseThrow().isAfter(hoje.agora()))
            .limit(MAXIMO_DE_MARCOS)
            .collect(Collectors.toList());
  }

  /** A que um remédio de mesmo nome já tem. */
  public Dose doseDe(String nome) {
    return itens.stream()
        .filter(outro -> Estoque.nomeIgual(outro.titulo()).equals(Estoque.nomeIgual(nome)))
        .map(outro -> outro.plano().detalhes().dose())
        .filter(Dose::informada)
        .findFirst()
        .orElse(Dose.nenhuma());
  }

  /** Nulo quando a pessoa ainda não contou. */
  public Integer resta(String nome, BigDecimal miligramas) {
    var chave = Estoque.chave(nome, miligramas);
    return estoques.stream()
        .filter(estoque -> estoque.chave().equals(chave))
        .findFirst()
        .map(Estoque::resta)
        .orElse(null);
  }
}

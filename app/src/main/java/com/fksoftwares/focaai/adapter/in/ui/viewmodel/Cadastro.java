package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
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

  Cadastro(Item item, List<Rotina> rotinas, Hoje hoje, MetodoDeFoco metodoPadrao) {
    this.metodoPadrao = metodoPadrao;
    this.item = item;
    this.rotinas = rotinas;
    this.marcos =
        hoje.daquiParaFrente().stream()
            .filter(marco -> marco.tipo() == TipoDeItem.MARCO)
            .filter(marco -> marco.comeca().orElseThrow().isAfter(hoje.agora()))
            .limit(MAXIMO_DE_MARCOS)
            .collect(Collectors.toList());
  }
}

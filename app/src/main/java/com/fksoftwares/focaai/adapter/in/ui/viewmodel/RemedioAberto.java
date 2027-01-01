package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.estoque.Estoque;
import com.fksoftwares.focaai.domain.estoque.Previsao;
import com.fksoftwares.focaai.domain.item.Porcao;
import java.util.List;
import java.util.Optional;

/** O que a tela de um remédio mostra além do item. */
public final class RemedioAberto {
  private final ItemDoDia item;
  private final List<Previsao> previsoes;

  /** Do mais recente para o mais antigo, para corrigir o que ficou sem marcar. */
  public final List<ItemDoDia> ultimosDias;

  RemedioAberto(ItemDoDia item, List<Previsao> previsoes, List<ItemDoDia> ultimosDias) {
    this.item = item;
    this.previsoes = previsoes;
    this.ultimosDias = ultimosDias;
  }

  /** Vazio enquanto a pessoa não disse quantos tem. */
  public Optional<Previsao> previsao(Porcao porcao) {
    var chave = Estoque.chave(item.titulo(), porcao.miligramas());
    return previsoes.stream()
        .filter(previsao -> previsao.estoque().chave().equals(chave))
        .findFirst();
  }
}

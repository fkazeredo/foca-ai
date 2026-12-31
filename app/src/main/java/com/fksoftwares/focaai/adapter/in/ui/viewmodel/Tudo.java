package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.time.LocalDate;
import java.util.List;

/** Tudo o que foi anotado, para as telas Tudo e Rotinas. */
public final class Tudo {
  public final LocalDate hoje;
  public final List<Item> itens;
  public final List<Rotina> rotinas;
  public final List<Distracao> distracoes;

  Tudo(LocalDate hoje, List<Item> itens, List<Rotina> rotinas, List<Distracao> distracoes) {
    this.hoje = hoje;
    this.itens = itens;
    this.rotinas = rotinas;
    this.distracoes = distracoes;
  }

  public String nomeDaRotina(Item item) {
    return item.plano()
        .rotina()
        .flatMap(id -> new Rotinas(rotinas).buscar(id))
        .map(rotina -> rotina.nome().texto())
        .orElse(null);
  }
}

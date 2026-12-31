package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.compra.ItemDeCompra;
import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.util.List;

/** Tudo o que a tela de listas mostra. */
public final class Listas {
  public final List<Tarefa> tarefas;
  public final List<Rotina> rotinas;
  public final List<Alarme> alarmes;
  public final List<ItemDeCompra> compras;
  public final List<Desejo> desejos;
  public final List<Distracao> distracoes;

  Listas(
      List<Tarefa> tarefas,
      List<Rotina> rotinas,
      List<Alarme> alarmes,
      List<ItemDeCompra> compras,
      List<Desejo> desejos,
      List<Distracao> distracoes) {
    this.tarefas = tarefas;
    this.rotinas = rotinas;
    this.alarmes = alarmes;
    this.compras = compras;
    this.desejos = desejos;
    this.distracoes = distracoes;
  }
}

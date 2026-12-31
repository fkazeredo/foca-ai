package com.fksoftwares.focaai.domain.compra;

import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;

public final class ItemDeCompra {
  private final Id id;
  private final Titulo nome;
  private boolean noCarrinho;

  public ItemDeCompra(Id id, Titulo nome, boolean noCarrinho) {
    this.id = id;
    this.nome = nome;
    this.noCarrinho = noCarrinho;
  }

  public static ItemDeCompra novo(Titulo nome) {
    return new ItemDeCompra(Id.novo(), nome, false);
  }

  public void alternar() {
    noCarrinho = !noCarrinho;
  }

  public Id id() {
    return id;
  }

  public Titulo nome() {
    return nome;
  }

  public boolean noCarrinho() {
    return noCarrinho;
  }
}

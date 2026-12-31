package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarComprasPort;
import com.fksoftwares.focaai.application.port.out.CompraRepositoryPort;
import com.fksoftwares.focaai.domain.compra.ItemDeCompra;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;

public final class GerenciarComprasUseCase implements GerenciarComprasPort {
  private final CompraRepositoryPort compras;

  public GerenciarComprasUseCase(CompraRepositoryPort compras) {
    this.compras = compras;
  }

  @Override
  public List<ItemDeCompra> listar() {
    return compras.todos();
  }

  @Override
  public void incluir(Titulo nome) {
    compras.salvar(ItemDeCompra.novo(nome));
  }

  @Override
  public void alternar(Id id) {
    compras
        .buscar(id)
        .ifPresent(
            item -> {
              item.alternar();
              compras.salvar(item);
            });
  }

  @Override
  public void tirarComprados() {
    for (var item : compras.todos()) if (item.noCarrinho()) compras.excluir(item.id());
  }
}

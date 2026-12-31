package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.CompraRepositoryPort;
import com.fksoftwares.focaai.domain.compra.ItemDeCompra;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ItemDeCompraMemoriaAdapter implements CompraRepositoryPort {
  private final Map<Id, ItemDeCompra> itens = new LinkedHashMap<>();

  @Override
  public List<ItemDeCompra> todos() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<ItemDeCompra> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(ItemDeCompra item) {
    itens.put(item.id(), item);
  }

  @Override
  public void excluir(Id id) {
    itens.remove(id);
  }
}

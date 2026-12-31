package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ItemMemoriaAdapter implements ItemRepositoryPort {
  private final Map<Id, Item> itens = new LinkedHashMap<>();

  @Override
  public List<Item> todos() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<Item> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(Item item) {
    itens.put(item.id(), item);
  }

  @Override
  public void excluir(Id id) {
    itens.remove(id);
  }
}

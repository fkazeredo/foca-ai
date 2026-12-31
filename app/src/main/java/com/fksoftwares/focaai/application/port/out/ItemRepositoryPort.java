package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface ItemRepositoryPort {
  List<Item> todos();

  Optional<Item> buscar(Id id);

  void salvar(Item item);

  void excluir(Id id);
}

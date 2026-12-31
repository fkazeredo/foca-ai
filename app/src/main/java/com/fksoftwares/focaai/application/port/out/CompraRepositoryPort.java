package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.compra.ItemDeCompra;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface CompraRepositoryPort {
  List<ItemDeCompra> todos();

  Optional<ItemDeCompra> buscar(Id id);

  void salvar(ItemDeCompra item);

  void excluir(Id id);
}

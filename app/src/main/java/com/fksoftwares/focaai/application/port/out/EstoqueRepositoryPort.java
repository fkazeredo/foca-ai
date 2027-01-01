package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.estoque.Estoque;
import java.util.List;
import java.util.Optional;

public interface EstoqueRepositoryPort {
  List<Estoque> todos();

  /** @param chave o nome e os miligramas, como em {@link Estoque#chave()} */
  Optional<Estoque> buscar(String chave);

  void salvar(Estoque estoque);

  void excluir(String chave);
}

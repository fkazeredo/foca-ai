package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.EstoqueRepositoryPort;
import com.fksoftwares.focaai.domain.estoque.Estoque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class EstoqueMemoriaAdapter implements EstoqueRepositoryPort {
  private final Map<String, Estoque> estoques = new LinkedHashMap<>();

  @Override
  public List<Estoque> todos() {
    return List.copyOf(estoques.values());
  }

  @Override
  public Optional<Estoque> buscar(String chave) {
    return Optional.ofNullable(estoques.get(chave));
  }

  @Override
  public void salvar(Estoque estoque) {
    estoques.put(estoque.chave(), estoque);
  }

  @Override
  public void excluir(String chave) {
    estoques.remove(chave);
  }
}

package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TarefaMemoriaAdapter implements TarefaRepositoryPort {
  private final Map<Id, Tarefa> itens = new LinkedHashMap<>();

  @Override
  public List<Tarefa> todas() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<Tarefa> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(Tarefa item) {
    itens.put(item.id(), item);
  }

  @Override
  public void excluir(Id id) {
    itens.remove(id);
  }
}

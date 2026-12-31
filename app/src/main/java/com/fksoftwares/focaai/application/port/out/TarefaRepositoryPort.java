package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.util.List;
import java.util.Optional;

public interface TarefaRepositoryPort {
  List<Tarefa> todas();

  Optional<Tarefa> buscar(Id id);

  void salvar(Tarefa tarefa);

  void excluir(Id id);
}

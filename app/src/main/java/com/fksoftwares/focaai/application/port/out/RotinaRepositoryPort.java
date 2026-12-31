package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface RotinaRepositoryPort {
  List<Rotina> todas();

  Optional<Rotina> buscar(Id id);

  void salvar(Rotina rotina);

  void excluir(Id id);
}

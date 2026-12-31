package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface DesejoRepositoryPort {
  List<Desejo> todos();

  Optional<Desejo> buscar(Id id);

  void salvar(Desejo desejo);
}

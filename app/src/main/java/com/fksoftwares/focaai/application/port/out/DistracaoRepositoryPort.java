package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface DistracaoRepositoryPort {
  List<Distracao> todas();

  Optional<Distracao> buscar(Id id);

  void salvar(Distracao distracao);
}

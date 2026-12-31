package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface AlarmeRepositoryPort {
  List<Alarme> todos();

  Optional<Alarme> buscar(Id id);

  void salvar(Alarme alarme);

  void excluir(Id id);
}

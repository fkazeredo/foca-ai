package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface CompromissoRepositoryPort {
  List<Compromisso> todos();

  Optional<Compromisso> buscar(Id id);

  void salvar(Compromisso compromisso);

  void excluir(Id id);
}

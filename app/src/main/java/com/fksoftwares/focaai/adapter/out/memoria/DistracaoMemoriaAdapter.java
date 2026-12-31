package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.DistracaoRepositoryPort;
import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class DistracaoMemoriaAdapter implements DistracaoRepositoryPort {
  private final Map<Id, Distracao> itens = new LinkedHashMap<>();

  @Override
  public List<Distracao> todas() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<Distracao> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(Distracao item) {
    itens.put(item.id(), item);
  }
}

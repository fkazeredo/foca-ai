package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.AlarmeRepositoryPort;
import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class AlarmeMemoriaAdapter implements AlarmeRepositoryPort {
  private final Map<Id, Alarme> itens = new LinkedHashMap<>();

  @Override
  public List<Alarme> todos() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<Alarme> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(Alarme item) {
    itens.put(item.id(), item);
  }

  @Override
  public void excluir(Id id) {
    itens.remove(id);
  }
}

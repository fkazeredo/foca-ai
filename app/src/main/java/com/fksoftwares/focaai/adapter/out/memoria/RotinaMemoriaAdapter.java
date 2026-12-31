package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RotinaMemoriaAdapter implements RotinaRepositoryPort {
  private final Map<Id, Rotina> itens = new LinkedHashMap<>();

  @Override
  public List<Rotina> todas() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<Rotina> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(Rotina item) {
    itens.put(item.id(), item);
  }

  @Override
  public void excluir(Id id) {
    itens.remove(id);
  }
}

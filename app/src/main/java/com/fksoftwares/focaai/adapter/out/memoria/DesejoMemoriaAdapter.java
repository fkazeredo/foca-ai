package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.DesejoRepositoryPort;
import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class DesejoMemoriaAdapter implements DesejoRepositoryPort {
  private final Map<Id, Desejo> itens = new LinkedHashMap<>();

  @Override
  public List<Desejo> todos() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<Desejo> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(Desejo item) {
    itens.put(item.id(), item);
  }
}

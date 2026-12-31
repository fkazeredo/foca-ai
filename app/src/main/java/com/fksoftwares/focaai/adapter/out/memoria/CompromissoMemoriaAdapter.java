package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.CompromissoRepositoryPort;
import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class CompromissoMemoriaAdapter implements CompromissoRepositoryPort {
  private final Map<Id, Compromisso> itens = new LinkedHashMap<>();

  @Override
  public List<Compromisso> todos() {
    return new ArrayList<>(itens.values());
  }

  @Override
  public Optional<Compromisso> buscar(Id id) {
    return Optional.ofNullable(itens.get(id));
  }

  @Override
  public void salvar(Compromisso item) {
    itens.put(item.id(), item);
  }

  @Override
  public void excluir(Id id) {
    itens.remove(id);
  }
}

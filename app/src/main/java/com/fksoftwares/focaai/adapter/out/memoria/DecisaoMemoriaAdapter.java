package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.decisao.Regra;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class DecisaoMemoriaAdapter implements DecisaoRepositoryPort {
  private final Map<Id, Decisao> decisoes = new LinkedHashMap<>();
  private final Map<Id, Regra> regras = new LinkedHashMap<>();

  @Override
  public List<Decisao> todas() {
    return new ArrayList<>(decisoes.values());
  }

  @Override
  public Optional<Decisao> buscar(Id id) {
    return Optional.ofNullable(decisoes.get(id));
  }

  @Override
  public void salvar(Decisao decisao) {
    decisoes.put(decisao.id(), decisao);
  }

  @Override
  public void excluir(Id decisao) {
    decisoes.remove(decisao);
  }

  @Override
  public List<Regra> regras() {
    return new ArrayList<>(regras.values());
  }

  @Override
  public void salvar(Regra regra) {
    regras.put(regra.id(), regra);
  }

  @Override
  public void excluirRegra(Id regra) {
    regras.remove(regra);
  }
}

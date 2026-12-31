package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.decisao.Regra;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface DecisaoRepositoryPort {
  List<Decisao> todas();

  Optional<Decisao> buscar(Id id);

  void salvar(Decisao decisao);

  void excluir(Id decisao);

  List<Regra> regras();

  void salvar(Regra regra);

  void excluirRegra(Id regra);
}

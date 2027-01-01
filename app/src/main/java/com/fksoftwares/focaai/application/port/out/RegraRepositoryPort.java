package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.regra.Ocorrencia;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;
import java.util.List;

public interface RegraRepositoryPort {
  /** As que a pessoa criou e as de fábrica que ela mudou. */
  List<Regra> todas();

  void salvar(Regra regra);

  void excluir(Id regra);

  List<Ocorrencia> ocorrenciasDesde(LocalDateTime inicio);

  void registrar(Ocorrencia ocorrencia);
}

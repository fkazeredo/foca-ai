package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.diario.Observacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;

public interface DiarioRepositoryPort {
  List<RegistroDoDia> dias();

  void salvar(RegistroDoDia registro);

  List<Observacao> observacoes();

  void salvar(Observacao observacao);

  void excluirObservacao(Id id);
}

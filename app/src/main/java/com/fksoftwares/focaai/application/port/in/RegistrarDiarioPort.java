package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.diario.Observacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Set;

public interface RegistrarDiarioPort {
  List<RegistroDoDia> dias();

  void salvar(RegistroDoDia registro);

  List<Observacao> observacoes();

  void observar(String texto);

  void excluirObservacao(Id id);

  /** Leva para o PDF somente o que foi escolhido. */
  void exportar(Set<Id> escolhidas, String destino);
}

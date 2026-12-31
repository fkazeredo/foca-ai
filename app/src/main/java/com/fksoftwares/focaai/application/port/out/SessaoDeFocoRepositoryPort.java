package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import java.util.Optional;

public interface SessaoDeFocoRepositoryPort {
  Optional<SessaoDeFoco> aberta();

  void salvar(SessaoDeFoco sessao);

  void limpar();
}

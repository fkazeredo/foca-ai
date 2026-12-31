package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.saida.Saida;
import java.util.Optional;

public interface SaidaRepositoryPort {
  Optional<Saida> aberta();

  /** A última saída encerrada, para repetir a configuração. */
  Optional<Saida> ultima();

  void salvar(Saida saida);

  void encerrar(Saida saida);
}

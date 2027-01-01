package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.shared.Feriado;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FeriadoRepositoryPort {
  /** Em ordem de data. */
  List<Feriado> todos();

  void salvar(Feriado feriado);

  void excluir(LocalDate dia);

  default Optional<Feriado> em(LocalDate dia) {
    return todos().stream().filter(feriado -> feriado.dia().equals(dia)).findFirst();
  }
}

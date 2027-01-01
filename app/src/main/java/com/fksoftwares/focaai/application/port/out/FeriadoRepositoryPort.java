package com.fksoftwares.focaai.application.port.out;

import java.time.LocalDate;
import java.util.Set;

public interface FeriadoRepositoryPort {
  Set<LocalDate> todos();

  void salvar(LocalDate dia);

  void excluir(LocalDate dia);
}

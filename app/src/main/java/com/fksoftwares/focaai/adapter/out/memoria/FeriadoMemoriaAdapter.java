package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import java.time.LocalDate;
import java.util.Set;
import java.util.TreeSet;

public final class FeriadoMemoriaAdapter implements FeriadoRepositoryPort {
  private final Set<LocalDate> dias = new TreeSet<>();

  @Override
  public Set<LocalDate> todos() {
    return Set.copyOf(dias);
  }

  @Override
  public void salvar(LocalDate dia) {
    dias.add(dia);
  }

  @Override
  public void excluir(LocalDate dia) {
    dias.remove(dia);
  }
}

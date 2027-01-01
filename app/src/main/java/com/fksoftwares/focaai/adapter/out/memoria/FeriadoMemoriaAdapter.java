package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import com.fksoftwares.focaai.domain.shared.Feriado;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class FeriadoMemoriaAdapter implements FeriadoRepositoryPort {
  private final Map<LocalDate, Feriado> dias = new TreeMap<>();

  @Override
  public List<Feriado> todos() {
    return List.copyOf(dias.values());
  }

  @Override
  public void salvar(Feriado feriado) {
    dias.put(feriado.dia(), feriado);
  }

  @Override
  public void excluir(LocalDate dia) {
    dias.remove(dia);
  }
}

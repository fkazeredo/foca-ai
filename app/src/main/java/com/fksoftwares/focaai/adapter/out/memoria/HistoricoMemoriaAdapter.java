package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class HistoricoMemoriaAdapter implements HistoricoRepositoryPort {
  private final List<Registro> registros = new ArrayList<>();

  @Override
  public void registrar(Registro registro) {
    registros.add(registro);
  }

  @Override
  public List<Registro> de(Periodo periodo) {
    return registros.stream()
        .filter(registro -> periodo.contem(registro.dia()))
        .collect(Collectors.toList());
  }

  @Override
  public List<Registro> desde(LocalDate inicio) {
    return registros.stream()
        .filter(registro -> !registro.dia().isBefore(inicio))
        .collect(Collectors.toList());
  }

  @Override
  public List<Registro> sobre(Id item) {
    return registros.stream()
        .filter(registro -> registro.referencia().equals(Optional.of(item)))
        .collect(Collectors.toList());
  }

  @Override
  public void excluir(Id id) {
    registros.removeIf(registro -> registro.id().equals(id));
  }
}

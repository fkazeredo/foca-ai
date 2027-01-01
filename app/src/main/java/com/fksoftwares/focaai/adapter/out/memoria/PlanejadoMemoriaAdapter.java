package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.PlanejadoRepositoryPort;
import com.fksoftwares.focaai.domain.historico.Planejado;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class PlanejadoMemoriaAdapter implements PlanejadoRepositoryPort {
  private final List<Planejado> planejados = new ArrayList<>();
  private LocalDate desde;
  private LocalDate ate;

  @Override
  public Optional<LocalDate> desde() {
    return Optional.ofNullable(desde);
  }

  @Override
  public Optional<LocalDate> fechadoAte() {
    return Optional.ofNullable(ate);
  }

  @Override
  public void fechar(LocalDate novo, List<Planejado> novos) {
    if (desde == null) desde = novo.plusDays(1);
    ate = novo;
    planejados.addAll(novos);
  }

  @Override
  public List<Planejado> entre(LocalDate inicio, LocalDate fim) {
    return planejados.stream()
        .filter(item -> !item.dia().isBefore(inicio) && !item.dia().isAfter(fim))
        .collect(Collectors.toList());
  }
}

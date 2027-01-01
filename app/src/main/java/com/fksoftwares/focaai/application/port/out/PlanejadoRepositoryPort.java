package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.historico.Planejado;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** O plano de cada dia que já terminou. */
public interface PlanejadoRepositoryPort {
  /** O primeiro dia em que o plano passou a ser gravado. */
  Optional<LocalDate> desde();

  Optional<LocalDate> fechadoAte();

  /** Grava o plano dos dias que faltavam. Na primeira vez, só marca o começo. */
  void fechar(LocalDate ate, List<Planejado> planejados);

  List<Planejado> entre(LocalDate inicio, LocalDate fim);
}

package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/** Um feriado ou uma folga. A pessoa escolhe se as coisas do dia mudam ou continuam iguais. */
public interface MarcarFeriadoPort {
  /** O que existe no dia, para a pessoa decidir antes de marcar. */
  DiaDeFeriado consultar(LocalDate dia);

  /** @param rotinas as que valem no feriado, ou vazio para não mudar nada no dia */
  void marcar(LocalDate dia, Optional<Set<Id>> rotinas);

  /** Devolve o dia ao que ele seria. */
  void desmarcar(LocalDate dia);
}

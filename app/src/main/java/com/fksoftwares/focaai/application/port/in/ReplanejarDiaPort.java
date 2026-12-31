package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;

public interface ReplanejarDiaPort {
  Replanejamento avaliar();

  void mover(Id tarefa, LocalDate dia);
}

package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.foco.Instante;
import java.time.LocalDateTime;

public interface RelogioPort {
  LocalDateTime agora();

  Instante instante();
}

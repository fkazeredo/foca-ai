package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.aviso.Aviso;
import java.util.List;

public interface AgendadorDeAvisosPort {
  /** Substitui tudo o que estava programado. */
  void reprogramar(List<Aviso> avisos);
}

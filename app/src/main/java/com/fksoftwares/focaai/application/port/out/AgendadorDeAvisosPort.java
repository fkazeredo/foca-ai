package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.aviso.Aviso;
import java.util.List;

public interface AgendadorDeAvisosPort {
  /** Substitui tudo o que estava programado. */
  void reprogramar(List<Aviso> avisos);

  /** Marca uma repetição avulsa, que não depende da programação. */
  void adiar(Aviso aviso);
}

package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.preferencia.Preferencias;

public interface AjustarPreferenciasPort {
  Preferencias ler();

  void salvar(Preferencias preferencias);
}

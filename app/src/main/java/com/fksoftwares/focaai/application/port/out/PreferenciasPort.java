package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.preferencia.Preferencias;

public interface PreferenciasPort {
  Preferencias ler();

  void salvar(Preferencias preferencias);
}

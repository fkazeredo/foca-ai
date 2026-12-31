package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.domain.preferencia.Preferencias;

public final class PreferenciasMemoriaAdapter implements PreferenciasPort {
  private Preferencias atuais = Preferencias.iniciais();

  @Override
  public Preferencias ler() {
    return atuais;
  }

  @Override
  public void salvar(Preferencias preferencias) {
    atuais = preferencias;
  }
}

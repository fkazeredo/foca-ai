package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.AjustarPreferenciasPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.domain.preferencia.Preferencias;

public final class AjustarPreferenciasUseCase implements AjustarPreferenciasPort {
  private final PreferenciasPort preferencias;
  private final ProgramarAvisosPort avisos;

  public AjustarPreferenciasUseCase(PreferenciasPort preferencias, ProgramarAvisosPort avisos) {
    this.preferencias = preferencias;
    this.avisos = avisos;
  }

  @Override
  public Preferencias ler() {
    return preferencias.ler();
  }

  @Override
  public void salvar(Preferencias novas) {
    preferencias.salvar(novas);
    avisos.programar();
  }
}

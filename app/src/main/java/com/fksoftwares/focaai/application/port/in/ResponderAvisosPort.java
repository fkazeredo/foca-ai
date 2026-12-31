package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.aviso.Aviso;

public interface ResponderAvisosPort {
  /** Mostra o aviso, se ele ainda corresponder ao que está planejado. */
  void entregar(Aviso aviso);

  void entregarSoneca(Aviso aviso);

  void adiar(Aviso aviso);

  void dispensar(Aviso aviso);

  void concluir(Aviso aviso);
}

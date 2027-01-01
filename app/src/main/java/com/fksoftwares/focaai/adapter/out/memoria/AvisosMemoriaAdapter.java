package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.AgendadorDeAvisosPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

/** Mantém a demonstração em silêncio: nada é agendado nem notificado. */
public final class AvisosMemoriaAdapter implements AgendadorDeAvisosPort, NotificadorPort {
  @Override
  public void reprogramar(List<Aviso> avisos) {}

  @Override
  public void mostrar(Aviso aviso, Mensagem mensagem) {}

  @Override
  public void calar() {}

  @Override
  public void retirar(Id item) {}

  @Override
  public void retirar(TipoDeAviso tipo) {}

  @Override
  public void acompanhar(Optional<SessaoDeFoco> sessao) {}
}

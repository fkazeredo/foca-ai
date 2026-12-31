package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import java.util.Optional;

public interface NotificadorPort {
  void mostrar(Aviso aviso, Mensagem mensagem);

  void retirar(Aviso aviso);

  /** Mantém a contagem visível fora do aplicativo enquanto houver sessão. */
  void acompanhar(Optional<SessaoDeFoco> sessao);
}

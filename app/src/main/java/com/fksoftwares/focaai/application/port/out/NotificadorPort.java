package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.Optional;

public interface NotificadorPort {
  void mostrar(Aviso aviso, Mensagem mensagem);

  /** O que estiver tocando para, e continua na barra. */
  void calar();

  void retirar(Id item);

  void retirar(TipoDeAviso tipo);

  /** Mantém a contagem visível fora do aplicativo enquanto houver sessão. */
  void acompanhar(Optional<SessaoDeFoco> sessao);
}

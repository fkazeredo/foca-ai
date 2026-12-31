package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.item.Resposta;
import java.util.Optional;

public interface ResponderAvisosPort {
  /** Mostra o aviso, se ele ainda corresponder ao que está planejado. */
  void entregar(Aviso aviso);

  /** O que dizer agora sobre esse aviso. Vazio quando ele já foi resolvido. */
  Optional<Mensagem> conversar(Aviso aviso);

  void responder(Aviso aviso, Resposta resposta);

  /** Parar o som não é responder: o item continua aberto. */
  void pararSom(Aviso aviso);
}

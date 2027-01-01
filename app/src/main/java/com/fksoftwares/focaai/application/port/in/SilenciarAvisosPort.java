package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.preferencia.Silencio;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** O Não perturbe. Nele, um fim nulo quer dizer "até eu desligar". */
public interface SilenciarAvisosPort {
  /** Vazio quando está desligado ou já terminou. */
  Optional<Silencio> atual();

  /** Os alarmes que vão chegar calados, um por item. Sem fim marcado, olha as próximas 24 horas. */
  List<Aviso> oQueFicaCalado(LocalDateTime ate);

  /** Cala também o que estiver tocando agora. */
  void ligar(LocalDateTime ate);

  void desligar();
}

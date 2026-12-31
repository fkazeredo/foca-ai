package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Titulo;

public interface DecidirComCalmaPort {
  /** Guarda o que deu vontade e volta a perguntar depois. */
  void guardar(Titulo nome, Dinheiro preco, int horas);

  /** Anota que houve uma pausa, sem guardar o motivo. */
  void registrarPausa();
}

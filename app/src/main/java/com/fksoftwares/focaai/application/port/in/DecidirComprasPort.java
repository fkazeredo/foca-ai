package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;

public interface DecidirComprasPort {
  List<Desejo> esperando();

  void guardar(Titulo nome, Dinheiro preco, int horas);

  void adiar(Id id, int horas);

  void desistir(Id id);

  void comprar(Id id);

  /** Anota que houve uma pausa, sem guardar o motivo. */
  void registrarPausa();
}

package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;

/** A pessoa diz o que está faltando, e o app lembra até ela comprar. */
public interface ComprarRemedioPort {
  /** Os que ela já usa e os que marcou sem usar. */
  List<RemedioParaComprar> listar();

  void marcar(Titulo nome);

  /** Não precisa mais: não conta como comprado. Devolve como desfazer. */
  Runnable desmarcar(String nome);

  /** Devolve como desfazer. */
  Runnable comprei(String nome);
}

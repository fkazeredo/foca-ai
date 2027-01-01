package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import java.util.List;

public interface ConsultarAgendaPort {
  List<Dia> consultar(Periodo periodo);

  /** Por um pedaço do nome, sem ligar para acento ou maiúscula. Sem nada escrito, nada. */
  List<Achado> procurar(String nome);
}

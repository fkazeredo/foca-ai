package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import java.util.List;

public interface ConsultarAgendaPort {
  List<Dia> consultar(Periodo periodo);
}

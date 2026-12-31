package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;

public interface HistoricoRepositoryPort {
  void registrar(Registro registro);

  List<Registro> de(Periodo periodo);

  List<Registro> sobre(Id item);

  void excluir(Id registro);
}

package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.saida.Orcamento;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalTime;
import java.util.Optional;

public interface ConduzirSaidaPort {
  Optional<Saida> atual();

  Optional<Saida> ultima();

  void iniciar(Orcamento orcamento, LocalTime volta, String combinado, int minutosEntreLembretes);

  void gastar(Id recibo, Dinheiro valor);

  void desfazerUltimoGasto();

  void encerrar();
}

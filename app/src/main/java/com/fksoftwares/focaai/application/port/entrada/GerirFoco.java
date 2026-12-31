package com.fksoftwares.focaai.application.port.entrada;

import com.fksoftwares.focaai.domain.Foco;

public interface GerirFoco {
  void iniciar(String nome, String id, String data, String tipo, long agora, long segundos);

  void alternar(long agora);

  Foco foco();

  void encerrar(long agora, boolean salvar);
}

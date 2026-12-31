package com.fksoftwares.focaai.application.port.in;

public interface GuardarCopiaPort {
  void criar(String destino, char[] senha);

  void restaurar(String origem, char[] senha);
}

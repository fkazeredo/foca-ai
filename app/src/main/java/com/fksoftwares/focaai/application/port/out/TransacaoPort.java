package com.fksoftwares.focaai.application.port.out;

/** Tudo o que roda dentro é gravado junto ou não é gravado. */
public interface TransacaoPort {
  void executar(Runnable trabalho);
}

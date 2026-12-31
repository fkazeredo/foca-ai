package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.TransacaoPort;

public final class TransacaoRoomAdapter implements TransacaoPort {
  private final Banco banco;

  public TransacaoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public void executar(Runnable trabalho) {
    banco.runInTransaction(trabalho);
  }
}

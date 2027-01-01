package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.SobreposicaoRepositoryPort;
import java.util.Set;

public final class SobreposicaoRoomAdapter implements SobreposicaoRepositoryPort {
  private final Banco banco;

  public SobreposicaoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public Set<String> aceitas() {
    return Set.copyOf(banco.sobreposicoes().todas());
  }

  @Override
  public void aceitar(String chave) {
    var linha = new Tabelas.SobreposicaoLinha();
    linha.chave = chave;
    banco.sobreposicoes().gravar(linha);
  }
}

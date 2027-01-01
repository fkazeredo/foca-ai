package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.RemedioEmFaltaRepositoryPort;
import java.util.List;

public final class RemedioEmFaltaRoomAdapter implements RemedioEmFaltaRepositoryPort {
  private final Banco banco;

  public RemedioEmFaltaRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<String> todos() {
    return banco.remediosEmFalta().todos();
  }

  @Override
  public void incluir(String nome) {
    var linha = new Tabelas.RemedioEmFaltaLinha();
    linha.nome = nome;
    banco.remediosEmFalta().gravar(linha);
  }

  @Override
  public void tirar(String nome) {
    banco.remediosEmFalta().excluir(nome);
  }
}

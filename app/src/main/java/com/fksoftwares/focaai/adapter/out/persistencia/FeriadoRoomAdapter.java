package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

public final class FeriadoRoomAdapter implements FeriadoRepositoryPort {
  private final Banco banco;

  public FeriadoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public Set<LocalDate> todos() {
    return banco.rotinas().feriados().stream().map(Colunas::data).collect(Collectors.toSet());
  }

  @Override
  public void salvar(LocalDate dia) {
    var linha = new Tabelas.FeriadoLinha();
    linha.dia = dia.toString();
    banco.rotinas().gravar(linha);
  }

  @Override
  public void excluir(LocalDate dia) {
    banco.rotinas().excluirFeriado(dia.toString());
  }
}

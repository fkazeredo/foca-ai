package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import com.fksoftwares.focaai.domain.shared.Feriado;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public final class FeriadoRoomAdapter implements FeriadoRepositoryPort {
  private final Banco banco;

  public FeriadoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Feriado> todos() {
    return banco.rotinas().feriados().stream()
        .map(linha -> new Feriado(Colunas.data(linha.dia), linha.nome))
        .collect(Collectors.toList());
  }

  @Override
  public void salvar(Feriado feriado) {
    var linha = new Tabelas.FeriadoLinha();
    linha.dia = feriado.dia().toString();
    linha.nome = feriado.nome();
    banco.rotinas().gravar(linha);
  }

  @Override
  public void excluir(LocalDate dia) {
    banco.rotinas().excluirFeriado(dia.toString());
  }
}

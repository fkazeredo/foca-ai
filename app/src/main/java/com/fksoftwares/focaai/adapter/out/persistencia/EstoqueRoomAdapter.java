package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.EstoqueRepositoryPort;
import com.fksoftwares.focaai.domain.estoque.Estoque;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class EstoqueRoomAdapter implements EstoqueRepositoryPort {
  private final Banco banco;

  public EstoqueRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Estoque> todos() {
    return banco.estoques().todos().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  @Override
  public Optional<Estoque> buscar(String chave) {
    return Optional.ofNullable(banco.estoques().buscar(chave)).map(this::paraDominio);
  }

  private Estoque paraDominio(Tabelas.EstoqueLinha linha) {
    return new Estoque(
        linha.nome,
        new BigDecimal(linha.miligramas),
        linha.saldo,
        Colunas.data(linha.contadoEm));
  }

  @Override
  public void salvar(Estoque estoque) {
    var linha = new Tabelas.EstoqueLinha();
    linha.chave = estoque.chave();
    linha.nome = estoque.nome();
    linha.miligramas = estoque.miligramas().toPlainString();
    linha.saldo = estoque.saldo();
    linha.contadoEm = estoque.contadoEm().toString();
    banco.estoques().gravar(linha);
  }

  @Override
  public void excluir(String chave) {
    banco.estoques().excluir(chave);
  }
}

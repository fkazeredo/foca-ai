package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.CompraRepositoryPort;
import com.fksoftwares.focaai.domain.compra.ItemDeCompra;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class CompraRoomAdapter implements CompraRepositoryPort {
  private final Banco banco;

  public CompraRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<ItemDeCompra> todos() {
    return banco.compras().itens().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  @Override
  public Optional<ItemDeCompra> buscar(Id id) {
    return Optional.ofNullable(banco.compras().item(id.valor())).map(this::paraDominio);
  }

  @Override
  public void salvar(ItemDeCompra item) {
    var linha = new Tabelas.CompraLinha();
    linha.id = item.id().valor();
    linha.nome = item.nome().texto();
    linha.noCarrinho = item.noCarrinho();
    banco.compras().gravar(linha);
  }

  @Override
  public void excluir(Id id) {
    banco.compras().excluirItem(id.valor());
  }

  private ItemDeCompra paraDominio(Tabelas.CompraLinha linha) {
    return new ItemDeCompra(Id.de(linha.id), new Titulo(linha.nome), linha.noCarrinho);
  }
}

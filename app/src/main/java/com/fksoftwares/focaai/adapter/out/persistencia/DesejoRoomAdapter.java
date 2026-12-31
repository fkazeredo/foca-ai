package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.DesejoRepositoryPort;
import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class DesejoRoomAdapter implements DesejoRepositoryPort {
  private final Banco banco;

  public DesejoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Desejo> todos() {
    return banco.compras().desejos().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  @Override
  public Optional<Desejo> buscar(Id id) {
    return Optional.ofNullable(banco.compras().desejo(id.valor())).map(this::paraDominio);
  }

  @Override
  public void salvar(Desejo desejo) {
    var linha = new Tabelas.DesejoLinha();
    linha.id = desejo.id().valor();
    linha.nome = desejo.nome().texto();
    linha.centavos = desejo.preco().emCentavos();
    linha.reverEm = desejo.reverEm().toString();
    linha.estado = desejo.estado().name();
    banco.compras().gravar(linha);
  }

  private Desejo paraDominio(Tabelas.DesejoLinha linha) {
    return new Desejo(
        Id.de(linha.id),
        new Titulo(linha.nome),
        Dinheiro.centavos(linha.centavos),
        Colunas.instante(linha.reverEm),
        Desejo.Estado.valueOf(linha.estado));
  }
}

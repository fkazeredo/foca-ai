package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.DistracaoRepositoryPort;
import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class DistracaoRoomAdapter implements DistracaoRepositoryPort {
  private final Banco banco;

  public DistracaoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Distracao> todas() {
    return banco.foco().distracoes().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  @Override
  public Optional<Distracao> buscar(Id id) {
    return Optional.ofNullable(banco.foco().distracao(id.valor())).map(this::paraDominio);
  }

  @Override
  public void salvar(Distracao distracao) {
    var linha = new Tabelas.DistracaoLinha();
    linha.id = distracao.id().valor();
    linha.texto = distracao.texto().texto();
    linha.anotadaEm = distracao.anotadaEm().toString();
    linha.resolvida = distracao.resolvida();
    banco.foco().gravar(linha);
  }

  private Distracao paraDominio(Tabelas.DistracaoLinha linha) {
    return new Distracao(
        Id.de(linha.id),
        new Titulo(linha.texto),
        Colunas.instante(linha.anotadaEm),
        linha.resolvida);
  }
}

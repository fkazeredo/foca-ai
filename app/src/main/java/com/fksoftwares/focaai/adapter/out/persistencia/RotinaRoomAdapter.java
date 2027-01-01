package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class RotinaRoomAdapter implements RotinaRepositoryPort {
  private final Banco banco;

  public RotinaRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Rotina> todas() {
    return banco.rotinas().todas().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  @Override
  public Optional<Rotina> buscar(Id id) {
    return Optional.ofNullable(banco.rotinas().buscar(id.valor())).map(this::paraDominio);
  }

  @Override
  public void salvar(Rotina rotina) {
    var linha = new Tabelas.RotinaLinha();
    linha.id = rotina.id().valor();
    linha.nome = rotina.nome().texto();
    linha.dias = rotina.dias().codigo();
    linha.inicio = rotina.inicio().toString();
    linha.ultimoDia = Colunas.texto(rotina.ultimoDia().orElse(null));
    var excecoes = new ArrayList<Tabelas.ExcecaoLinha>();
    rotina.excecoes().forEach((dia, ligada) -> excecoes.add(excecao(linha.id, dia, ligada)));
    banco.runInTransaction(
        () -> {
          banco.rotinas().gravar(linha);
          banco.rotinas().excluirExcecoes(linha.id);
          banco.rotinas().gravar(excecoes);
        });
  }

  private Tabelas.ExcecaoLinha excecao(String rotina, LocalDate dia, boolean ligada) {
    var linha = new Tabelas.ExcecaoLinha();
    linha.rotina = rotina;
    linha.dia = dia.toString();
    linha.ligada = ligada;
    return linha;
  }

  @Override
  public void excluir(Id id) {
    banco.runInTransaction(
        () -> {
          banco.rotinas().excluir(id.valor());
          banco.rotinas().excluirExcecoes(id.valor());
        });
  }

  private Rotina paraDominio(Tabelas.RotinaLinha linha) {
    return new Rotina(
        Id.de(linha.id),
        new Titulo(linha.nome),
        Recorrencia.de(linha.dias),
        Colunas.data(linha.inicio),
        Colunas.data(linha.ultimoDia),
        banco.rotinas().excecoes(linha.id).stream()
            .collect(Collectors.toMap(e -> Colunas.data(e.dia), e -> e.ligada)));
  }
}

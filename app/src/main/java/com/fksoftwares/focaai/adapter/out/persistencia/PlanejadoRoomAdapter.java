package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.PlanejadoRepositoryPort;
import com.fksoftwares.focaai.domain.historico.Planejado;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class PlanejadoRoomAdapter implements PlanejadoRepositoryPort {
  private final Banco banco;

  public PlanejadoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public Optional<LocalDate> desde() {
    return Optional.ofNullable(banco.planejados().fechamento())
        .map(linha -> Colunas.data(linha.desde));
  }

  @Override
  public Optional<LocalDate> fechadoAte() {
    return Optional.ofNullable(banco.planejados().fechamento())
        .map(linha -> Colunas.data(linha.ate));
  }

  @Override
  public void fechar(LocalDate ate, List<Planejado> planejados) {
    banco.runInTransaction(
        () -> {
          var linha = new Tabelas.FechamentoLinha();
          linha.desde = desde().orElse(ate.plusDays(1)).toString();
          linha.ate = ate.toString();
          banco.planejados().gravar(linha);
          banco
              .planejados()
              .gravar(planejados.stream().map(this::paraLinha).collect(Collectors.toList()));
        });
  }

  @Override
  public List<Planejado> entre(LocalDate inicio, LocalDate fim) {
    return banco.planejados().entre(inicio.toString(), fim.toString()).stream()
        .map(this::paraDominio)
        .collect(Collectors.toList());
  }

  private Tabelas.PlanejadoLinha paraLinha(Planejado planejado) {
    var linha = new Tabelas.PlanejadoLinha();
    linha.dia = planejado.dia().toString();
    linha.item = planejado.item().valor();
    linha.titulo = planejado.titulo();
    linha.assunto = planejado.assunto();
    linha.rotina = planejado.rotina();
    linha.previsto = Colunas.texto(planejado.previsto().orElse(null));
    linha.minutos = planejado.minutos();
    linha.repete = planejado.repete();
    return linha;
  }

  private Planejado paraDominio(Tabelas.PlanejadoLinha linha) {
    return new Planejado(
        Colunas.data(linha.dia),
        Id.de(linha.item),
        linha.titulo,
        linha.assunto,
        linha.rotina,
        Colunas.instante(linha.previsto),
        linha.minutos,
        linha.repete);
  }
}

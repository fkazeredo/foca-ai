package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.CompromissoRepositoryPort;
import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.agenda.PlanoDeCompromisso;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class CompromissoRoomAdapter implements CompromissoRepositoryPort {
  private final Banco banco;

  public CompromissoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Compromisso> todos() {
    return banco.compromissos().todos().stream()
        .map(this::paraDominio)
        .collect(Collectors.toList());
  }

  @Override
  public Optional<Compromisso> buscar(Id id) {
    return Optional.ofNullable(banco.compromissos().buscar(id.valor())).map(this::paraDominio);
  }

  @Override
  public void salvar(Compromisso compromisso) {
    banco.runInTransaction(
        () -> {
          banco.compromissos().gravar(paraLinha(compromisso));
          banco
              .compromissos()
              .gravar(
                  compromisso.cancelados().stream()
                      .map(dia -> cancelamento(compromisso.id(), dia))
                      .collect(Collectors.toList()));
        });
  }

  @Override
  public void excluir(Id id) {
    banco.runInTransaction(
        () -> {
          banco.compromissos().excluir(id.valor());
          banco.compromissos().excluirCancelamentos(id.valor());
        });
  }

  private Compromisso paraDominio(Tabelas.CompromissoLinha linha) {
    var plano =
        new PlanoDeCompromisso(
            new Titulo(linha.titulo),
            Colunas.data(linha.dia),
            Colunas.hora(linha.comeca),
            Colunas.hora(linha.termina),
            Recorrencia.de(linha.recorrencia),
            linha.preparo,
            linha.trajeto,
            linha.antecedencia,
            ModoDeAviso.valueOf(linha.aviso));
    var cancelados =
        banco.compromissos().cancelamentos(linha.id).stream()
            .map(LocalDate::parse)
            .collect(Collectors.toList());
    return new Compromisso(Id.de(linha.id), plano, cancelados);
  }

  private Tabelas.CompromissoLinha paraLinha(Compromisso compromisso) {
    var plano = compromisso.plano();
    var linha = new Tabelas.CompromissoLinha();
    linha.id = compromisso.id().valor();
    linha.titulo = compromisso.titulo();
    linha.dia = plano.dia().toString();
    linha.comeca = plano.comeca().toString();
    linha.termina = plano.termina().toString();
    linha.recorrencia = plano.recorrencia().codigo();
    linha.preparo = plano.minutosDePreparo();
    linha.trajeto = plano.minutosDeTrajeto();
    linha.antecedencia = plano.minutosDeAntecedencia();
    linha.aviso = plano.aviso().name();
    return linha;
  }

  private Tabelas.CancelamentoLinha cancelamento(Id compromisso, LocalDate dia) {
    var linha = new Tabelas.CancelamentoLinha();
    linha.compromisso = compromisso.valor();
    linha.dia = dia.toString();
    return linha;
  }
}

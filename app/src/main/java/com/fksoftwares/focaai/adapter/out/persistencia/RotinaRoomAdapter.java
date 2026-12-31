package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.rotina.Execucao;
import com.fksoftwares.focaai.domain.rotina.Gatilho;
import com.fksoftwares.focaai.domain.rotina.PlanoDeRotina;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Etapas;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class RotinaRoomAdapter implements RotinaRepositoryPort {
  private static final String ROTEIRO = "roteiro";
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
    var id = rotina.id();
    banco.runInTransaction(
        () -> {
          banco.rotinas().gravar(paraLinha(rotina));
          banco.etapas().excluirDe(id.valor());
          banco
              .etapas()
              .gravar(Colunas.linhas(id, ROTEIRO, Etapas.de(rotina.plano().etapas())));
          for (var execucao : rotina.execucoes())
            banco.etapas().gravar(Colunas.linhas(id, execucao.dia().toString(), execucao.etapas()));
          banco
              .rotinas()
              .gravar(
                  rotina.execucoes().stream()
                      .map(execucao -> paraLinha(id, execucao))
                      .collect(Collectors.toList()));
        });
  }

  @Override
  public void excluir(Id id) {
    banco.runInTransaction(
        () -> {
          banco.rotinas().excluir(id.valor());
          banco.rotinas().excluirExecucoes(id.valor());
          banco.etapas().excluirDe(id.valor());
        });
  }

  private Rotina paraDominio(Tabelas.RotinaLinha linha) {
    var etapas = banco.etapas().de(linha.id);
    var plano =
        new PlanoDeRotina(
            new Titulo(linha.titulo),
            Colunas.data(linha.inicio),
            Recorrencia.de(linha.recorrencia),
            gatilho(linha),
            linha.minutos,
            Colunas.etapas(etapas, ROTEIRO).textos(),
            ModoDeAviso.valueOf(linha.aviso));
    var execucoes =
        banco.rotinas().execucoes(linha.id).stream()
            .map(
                execucao ->
                    new Execucao(
                        Colunas.data(execucao.dia),
                        Execucao.Estado.valueOf(execucao.estado),
                        Colunas.etapas(etapas, execucao.dia),
                        execucao.pista,
                        Colunas.instante(execucao.liberadaPara)))
            .collect(Collectors.toList());
    return new Rotina(Id.de(linha.id), plano, linha.pausada, execucoes);
  }

  private Gatilho gatilho(Tabelas.RotinaLinha linha) {
    if (linha.aposItem != null) return Gatilho.apos(Id.de(linha.aposItem), linha.aposMinutos);
    return linha.hora == null ? Gatilho.livre() : Gatilho.as(Colunas.hora(linha.hora));
  }

  private Tabelas.RotinaLinha paraLinha(Rotina rotina) {
    var plano = rotina.plano();
    var linha = new Tabelas.RotinaLinha();
    linha.id = rotina.id().valor();
    linha.titulo = rotina.titulo();
    linha.inicio = plano.inicio().toString();
    linha.recorrencia = plano.recorrencia().codigo();
    linha.hora = Colunas.texto(plano.gatilho().hora().orElse(null));
    linha.aposItem = Colunas.texto(plano.gatilho().origem().orElse(null));
    linha.aposMinutos = plano.gatilho().minutosDepois();
    linha.minutos = plano.minutosEstimados();
    linha.aviso = plano.aviso().name();
    linha.pausada = rotina.pausada();
    return linha;
  }

  private Tabelas.ExecucaoLinha paraLinha(Id rotina, Execucao execucao) {
    var linha = new Tabelas.ExecucaoLinha();
    linha.rotina = rotina.valor();
    linha.dia = execucao.dia().toString();
    linha.estado = execucao.estado().name();
    linha.pista = execucao.pista();
    linha.liberadaPara = Colunas.texto(execucao.liberadaPara().orElse(null));
    return linha;
  }
}

package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Titulo;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class TarefaRoomAdapter implements TarefaRepositoryPort {
  private static final String PASSOS = "";
  private final Banco banco;

  public TarefaRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Tarefa> todas() {
    var etapas =
        banco.etapas().todas().stream().collect(Collectors.groupingBy(linha -> linha.dono));
    return banco.tarefas().todas().stream()
        .map(linha -> paraDominio(linha, etapas.getOrDefault(linha.id, List.of())))
        .collect(Collectors.toList());
  }

  @Override
  public Optional<Tarefa> buscar(Id id) {
    return Optional.ofNullable(banco.tarefas().buscar(id.valor()))
        .map(linha -> paraDominio(linha, banco.etapas().de(linha.id)));
  }

  @Override
  public void salvar(Tarefa tarefa) {
    banco.runInTransaction(
        () -> {
          banco.tarefas().gravar(paraLinha(tarefa));
          banco.etapas().excluirDe(tarefa.id().valor());
          banco.etapas().gravar(Colunas.linhas(tarefa.id(), PASSOS, tarefa.etapas()));
        });
  }

  @Override
  public void excluir(Id id) {
    banco.runInTransaction(
        () -> {
          banco.tarefas().excluir(id.valor());
          banco.etapas().excluirDe(id.valor());
        });
  }

  private Tarefa paraDominio(Tabelas.TarefaLinha linha, List<Tabelas.EtapaLinha> linhas) {
    var etapas = Colunas.etapas(linhas, PASSOS);
    var plano =
        new PlanoDeTarefa(
            new Titulo(linha.titulo),
            Colunas.data(linha.dia),
            Colunas.hora(linha.hora),
            linha.minutos,
            Prioridade.valueOf(linha.prioridade),
            etapas.textos(),
            ModoDeAviso.valueOf(linha.aviso));
    return new Tarefa(
        Id.de(linha.id),
        plano,
        etapas,
        linha.pista,
        linha.fixada,
        Colunas.instante(linha.concluidaEm));
  }

  private Tabelas.TarefaLinha paraLinha(Tarefa tarefa) {
    var plano = tarefa.plano();
    var linha = new Tabelas.TarefaLinha();
    linha.id = tarefa.id().valor();
    linha.titulo = tarefa.titulo();
    linha.dia = Colunas.texto(plano.dia().orElse(null));
    linha.hora = Colunas.texto(plano.hora().orElse(null));
    linha.minutos = plano.minutosEstimados();
    linha.prioridade = plano.prioridade().name();
    linha.aviso = plano.aviso().name();
    linha.pista = tarefa.pista();
    linha.fixada = tarefa.fixada();
    linha.concluidaEm = Colunas.texto(tarefa.concluidaEm().orElse(null));
    return linha;
  }
}

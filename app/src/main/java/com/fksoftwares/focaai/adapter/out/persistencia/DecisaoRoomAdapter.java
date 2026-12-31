package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.domain.decisao.Alternativa;
import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.decisao.Dilema;
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.decisao.Regra;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class DecisaoRoomAdapter implements DecisaoRepositoryPort {
  private static final String SEPARADOR = ",";
  private final Banco banco;

  public DecisaoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Decisao> todas() {
    return banco.decisoes().todas().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  @Override
  public Optional<Decisao> buscar(Id id) {
    return Optional.ofNullable(banco.decisoes().buscar(id.valor())).map(this::paraDominio);
  }

  @Override
  public void salvar(Decisao decisao) {
    var dilema = decisao.reflexao().dilema();
    var linha = new Tabelas.DecisaoLinha();
    linha.id = decisao.id().valor();
    linha.caminho = dilema.caminho().name();
    linha.assunto = dilema.assunto().texto();
    linha.centavos = dilema.valor().emCentavos();
    linha.detalhe = dilema.detalhe();
    linha.respostas =
        decisao.reflexao().respostas().stream()
            .map(Alternativa::name)
            .collect(Collectors.joining(SEPARADOR));
    linha.escolha = decisao.escolha().name();
    linha.quando = decisao.quando().toString();
    linha.voltarEm = Colunas.texto(decisao.voltarEm().orElse(null));
    linha.plano = Colunas.texto(decisao.plano().orElse(null));
    linha.razao = decisao.razao();
    linha.diasEsperados = decisao.diasEsperados();
    linha.avaliacao = Colunas.texto(decisao.ultimaResposta().orElse(null));
    banco.decisoes().gravar(linha);
  }

  @Override
  public void excluir(Id decisao) {
    banco.decisoes().excluir(decisao.valor());
  }

  @Override
  public List<Regra> regras() {
    return banco.decisoes().regras().stream()
        .map(linha -> new Regra(Id.de(linha.id), Dinheiro.centavos(linha.centavos), linha.dias))
        .collect(Collectors.toList());
  }

  @Override
  public void salvar(Regra regra) {
    var linha = new Tabelas.RegraLinha();
    linha.id = regra.id().valor();
    linha.centavos = regra.limite().emCentavos();
    linha.dias = regra.dias();
    banco.decisoes().gravar(linha);
  }

  @Override
  public void excluirRegra(Id regra) {
    banco.decisoes().excluirRegra(regra.valor());
  }

  private Decisao paraDominio(Tabelas.DecisaoLinha linha) {
    var dilema =
        new Dilema(
            Caminho.valueOf(linha.caminho),
            new Titulo(linha.assunto),
            Dinheiro.centavos(linha.centavos),
            linha.detalhe);
    return new Decisao(
        Id.de(linha.id),
        Reflexao.reconstituir(dilema, respostas(linha.respostas)),
        Decisao.Escolha.valueOf(linha.escolha),
        Colunas.instante(linha.quando),
        Colunas.instante(linha.voltarEm),
        linha.plano == null ? null : PlanoSeVoltar.valueOf(linha.plano),
        linha.razao,
        linha.diasEsperados,
        linha.avaliacao == null ? null : Avaliacao.valueOf(linha.avaliacao));
  }

  private List<Alternativa> respostas(String coluna) {
    if (coluna.isEmpty()) return List.of();
    return Arrays.stream(coluna.split(SEPARADOR))
        .map(Alternativa::valueOf)
        .collect(Collectors.toList());
  }
}

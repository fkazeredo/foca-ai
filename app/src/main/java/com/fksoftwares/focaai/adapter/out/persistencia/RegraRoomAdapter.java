package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.domain.regra.Atitude;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Ocorrencia;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

public final class RegraRoomAdapter implements RegraRepositoryPort {
  private final Banco banco;

  public RegraRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Regra> todas() {
    var porId = new LinkedHashMap<String, List<Tabelas.RegraLinha>>();
    for (var linha : banco.regras().todas())
      porId.computeIfAbsent(linha.id, id -> new ArrayList<>()).add(linha);
    return porId.values().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  private Regra paraDominio(List<Tabelas.RegraLinha> linhas) {
    var atual = linhas.stream().filter(linha -> !linha.futura).findFirst().orElseThrow();
    var futuros =
        linhas.stream().filter(linha -> linha.futura).findFirst().map(this::termos).orElse(null);
    return new Regra(Id.de(atual.id), termos(atual), futuros, Colunas.data(atual.mudaEm));
  }

  private Termos termos(Tabelas.RegraLinha linha) {
    return new Termos(
        Momento.valueOf(linha.momento),
        Dinheiro.centavos(linha.centavos),
        Colunas.hora(linha.depoisDas),
        linha.vez,
        Atitude.valueOf(linha.atitude),
        linha.espera,
        linha.outraCoisa,
        linha.excecoes,
        linha.ligada);
  }

  @Override
  public void salvar(Regra regra) {
    var linhas = new ArrayList<Tabelas.RegraLinha>();
    var atual = linha(regra, regra.atuais());
    atual.mudaEm = Colunas.texto(regra.mudancaMarcada().orElse(null));
    linhas.add(atual);
    regra
        .futuros()
        .ifPresent(
            futuros -> {
              var futura = linha(regra, futuros);
              futura.futura = true;
              linhas.add(futura);
            });
    banco.regras().trocar(regra.id().valor(), linhas);
  }

  private Tabelas.RegraLinha linha(Regra regra, Termos termos) {
    var linha = new Tabelas.RegraLinha();
    linha.id = regra.id().valor();
    linha.momento = termos.momento().name();
    linha.centavos = termos.limite().emCentavos();
    linha.depoisDas = Colunas.texto(termos.depoisDas().orElse(null));
    linha.vez = termos.vez();
    linha.atitude = termos.atitude().name();
    linha.espera = termos.espera();
    linha.outraCoisa = termos.outraCoisa();
    linha.excecoes = termos.excecoes();
    linha.ligada = termos.ligada();
    return linha;
  }

  @Override
  public void excluir(Id regra) {
    banco.regras().excluir(regra.valor());
  }

  @Override
  public List<Ocorrencia> ocorrenciasDesde(LocalDateTime inicio) {
    return banco.regras().ocorrenciasDesde(inicio.toString()).stream()
        .map(
            linha ->
                new Ocorrencia(
                    Id.de(linha.id),
                    linha.regra == null ? null : Id.de(linha.regra),
                    Momento.valueOf(linha.momento),
                    linha.item == null ? null : Id.de(linha.item),
                    Colunas.instante(linha.quando),
                    Ocorrencia.Desfecho.valueOf(linha.desfecho),
                    linha.nota))
        .collect(Collectors.toList());
  }

  @Override
  public void registrar(Ocorrencia ocorrencia) {
    var linha = new Tabelas.OcorrenciaLinha();
    linha.id = ocorrencia.id().valor();
    linha.regra = Colunas.texto(ocorrencia.regra().orElse(null));
    linha.momento = ocorrencia.momento().name();
    linha.item = Colunas.texto(ocorrencia.item().orElse(null));
    linha.quando = ocorrencia.quando().toString();
    linha.desfecho = ocorrencia.desfecho().name();
    linha.nota = ocorrencia.nota();
    banco.regras().registrar(linha);
  }
}

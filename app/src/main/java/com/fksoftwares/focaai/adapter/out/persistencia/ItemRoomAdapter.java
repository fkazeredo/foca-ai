package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.domain.item.Andamento;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.Dose;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Porcao;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Etapas;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class ItemRoomAdapter implements ItemRepositoryPort {
  private static final String ROTEIRO = "";

  private final Banco banco;

  public ItemRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Item> todos() {
    var andamentos =
        banco.itens().andamentos().stream().collect(Collectors.groupingBy(linha -> linha.item));
    var etapas =
        banco.etapas().todas().stream().collect(Collectors.groupingBy(linha -> linha.dono));
    var doses =
        banco.estoques().doses().stream().collect(Collectors.groupingBy(linha -> linha.item));
    return banco.itens().todos().stream()
        .map(
            linha ->
                paraDominio(
                    linha,
                    doses.getOrDefault(linha.id, List.of()),
                    andamentos.getOrDefault(linha.id, List.of()),
                    etapas.getOrDefault(linha.id, List.of())))
        .collect(Collectors.toList());
  }

  @Override
  public Optional<Item> buscar(Id id) {
    return Optional.ofNullable(banco.itens().buscar(id.valor()))
        .map(
            linha ->
                paraDominio(
                    linha,
                    banco.estoques().doses(linha.id),
                    banco.itens().andamentos(linha.id),
                    banco.etapas().de(linha.id)));
  }

  @Override
  public void salvar(Item item) {
    var andamentos = new ArrayList<Tabelas.AndamentoLinha>();
    var etapas = new ArrayList<>(roteiro(item));
    for (var andamento : item.andamentos()) {
      andamentos.add(paraLinha(item.id(), andamento));
      etapas.addAll(Colunas.linhas(item.id(), andamento.dia().toString(), andamento.etapas()));
    }
    banco.runInTransaction(
        () -> {
          banco.itens().gravar(paraLinha(item));
          banco.itens().excluirAndamentos(item.id().valor());
          banco.itens().gravar(andamentos);
          banco.etapas().excluirDe(item.id().valor());
          banco.etapas().gravar(etapas);
          banco.estoques().excluirDoses(item.id().valor());
          banco.estoques().gravar(doses(item));
        });
  }

  private List<Tabelas.EtapaLinha> roteiro(Item item) {
    return Colunas.linhas(item.id(), ROTEIRO, Etapas.de(item.plano().etapas()));
  }

  @Override
  public void excluir(Id id) {
    banco.runInTransaction(
        () -> {
          banco.itens().excluir(id.valor());
          banco.itens().excluirAndamentos(id.valor());
          banco.etapas().excluirDe(id.valor());
          banco.estoques().excluirDoses(id.valor());
        });
  }

  private Item paraDominio(
      Tabelas.ItemLinha linha,
      List<Tabelas.DoseLinha> doses,
      List<Tabelas.AndamentoLinha> andamentos,
      List<Tabelas.EtapaLinha> etapas) {
    return new Item(
        Id.de(linha.id),
        plano(linha, doses, Colunas.etapas(etapas, ROTEIRO).textos()),
        Colunas.data(linha.primeiraEm),
        Colunas.data(linha.ultimoDia),
        andamentos.stream()
            .map(andamento -> andamento(andamento, etapas))
            .collect(Collectors.toList()));
  }

  private PlanoDeItem plano(
      Tabelas.ItemLinha linha, List<Tabelas.DoseLinha> doses, List<String> etapas) {
    return PlanoDeItem.de(TipoDeItem.valueOf(linha.tipo), new Titulo(linha.titulo))
            .quando(
                Quando.reconstituir(
                    Colunas.data(linha.dia),
                    Colunas.hora(linha.hora),
                    linha.madrugada,
                    id(linha.depoisDe),
                    Recorrencia.de(linha.recorrencia)))
            .avisando(Antecedencia.de(linha.notificacaoAntes, linha.alarmeAntes))
            .com(detalhes(linha).tomando(dose(doses)))
            .comEtapas(etapas)
            .naRotina(id(linha.rotina));
  }

  private Dose dose(List<Tabelas.DoseLinha> linhas) {
    return Dose.de(
        linhas.stream()
            .map(linha -> new Porcao(new BigDecimal(linha.miligramas), linha.unidades))
            .collect(Collectors.toList()));
  }

  private List<Tabelas.DoseLinha> doses(Item item) {
    var linhas = new ArrayList<Tabelas.DoseLinha>();
    for (var porcao : item.plano().detalhes().dose().porcoes()) {
      var linha = new Tabelas.DoseLinha();
      linha.item = item.id().valor();
      linha.posicao = linhas.size();
      linha.miligramas = porcao.miligramas().toPlainString();
      linha.unidades = porcao.unidades();
      linhas.add(linha);
    }
    return linhas;
  }

  private Id id(String coluna) {
    return coluna == null ? null : Id.de(coluna);
  }

  private Detalhes detalhes(Tabelas.ItemLinha linha) {
    return Detalhes.nenhum()
        .durando(linha.minutos)
        .saindo(linha.preparo, linha.trajeto)
        .anotando(linha.nota)
        .descrevendo(linha.descricao)
        .ate(Colunas.data(linha.prazo))
        .custando(Dinheiro.centavos(linha.centavos))
        .com(Prioridade.valueOf(linha.prioridade))
        .focando(linha.metodo == null ? null : MetodoDeFoco.de(linha.metodo));
  }

  private Andamento andamento(
      Tabelas.AndamentoLinha linha, List<Tabelas.EtapaLinha> etapas) {
    return new Andamento(
        Colunas.data(linha.dia),
        Andamento.Estado.valueOf(linha.estado),
        Colunas.instante(linha.respondidoEm),
        Colunas.etapas(etapas, linha.dia),
        linha.pista,
        Colunas.instante(linha.marcadoPara),
        linha.adiamentos,
        linha.combinado);
  }

  private Tabelas.ItemLinha paraLinha(Item item) {
    var plano = item.plano();
    var detalhes = plano.detalhes();
    var linha = new Tabelas.ItemLinha();
    linha.id = item.id().valor();
    linha.tipo = item.tipo().name();
    linha.titulo = item.titulo();
    linha.dia = Colunas.texto(plano.quando().dia().orElse(null));
    linha.hora = Colunas.texto(plano.quando().hora().orElse(null));
    linha.madrugada = plano.quando().madrugada();
    linha.depoisDe = Colunas.texto(plano.quando().depoisDe().orElse(null));
    linha.recorrencia = plano.quando().recorrencia().codigo();
    linha.rotina = Colunas.texto(plano.rotina().orElse(null));
    linha.notificacaoAntes = plano.antecedencia().notificacao();
    linha.alarmeAntes = plano.antecedencia().alarme();
    linha.minutos = detalhes.minutos();
    linha.preparo = detalhes.preparo();
    linha.trajeto = detalhes.trajeto();
    linha.nota = detalhes.nota();
    linha.descricao = detalhes.descricao();
    linha.prazo = Colunas.texto(detalhes.prazo().orElse(null));
    linha.centavos = detalhes.valor().emCentavos();
    linha.prioridade = detalhes.prioridade().name();
    linha.metodo = detalhes.metodo().map(MetodoDeFoco::codigo).orElse(null);
    linha.ultimoDia = Colunas.texto(item.ultimoDia().orElse(null));
    linha.primeiraEm = Colunas.texto(item.primeiraEm().orElse(null));
    return linha;
  }

  private Tabelas.AndamentoLinha paraLinha(Id item, Andamento andamento) {
    var linha = new Tabelas.AndamentoLinha();
    linha.item = item.valor();
    linha.dia = andamento.dia().toString();
    linha.estado = andamento.estado().name();
    linha.respondidoEm = Colunas.texto(andamento.respondidoEm().orElse(null));
    linha.pista = andamento.pista();
    linha.marcadoPara = Colunas.texto(andamento.marcadoPara().orElse(null));
    linha.adiamentos = andamento.adiamentos();
    linha.combinado = andamento.combinado();
    return linha;
  }
}

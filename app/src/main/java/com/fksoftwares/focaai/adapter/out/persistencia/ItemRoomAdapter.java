package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.domain.item.Andamento;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Planos;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Etapas;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
    var planos =
        banco.itens().planos().stream().collect(Collectors.groupingBy(linha -> linha.item));
    var etapas =
        banco.etapas().todas().stream().collect(Collectors.groupingBy(linha -> linha.dono));
    return banco.itens().todos().stream()
        .map(
            linha ->
                paraDominio(
                    linha,
                    planos.getOrDefault(linha.id, List.of()),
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
                    banco.itens().planos(linha.id),
                    banco.itens().andamentos(linha.id),
                    banco.etapas().de(linha.id)));
  }

  @Override
  public void salvar(Item item) {
    var andamentos = new ArrayList<Tabelas.AndamentoLinha>();
    var planos = new ArrayList<Tabelas.PlanoDeDiasLinha>();
    var etapas = new ArrayList<>(roteiro(item.id(), ROTEIRO, item.plano()));
    guardar(item.id(), Tabelas.PlanoDeDiasLinha.ATE, item.planos().anteriores(), planos, etapas);
    guardar(item.id(), Tabelas.PlanoDeDiasLinha.SO, item.planos().soNoDia(), planos, etapas);
    for (var andamento : item.andamentos()) {
      andamentos.add(paraLinha(item.id(), andamento));
      etapas.addAll(Colunas.linhas(item.id(), andamento.dia().toString(), andamento.etapas()));
    }
    banco.runInTransaction(
        () -> {
          banco.itens().gravar(paraLinha(item));
          banco.itens().excluirPlanos(item.id().valor());
          banco.itens().gravarPlanos(planos);
          banco.itens().excluirAndamentos(item.id().valor());
          banco.itens().gravar(andamentos);
          banco.etapas().excluirDe(item.id().valor());
          banco.etapas().gravar(etapas);
        });
  }

  private static void guardar(
      Id item,
      String alcance,
      Map<LocalDate, PlanoDeItem> deDias,
      List<Tabelas.PlanoDeDiasLinha> planos,
      List<Tabelas.EtapaLinha> etapas) {
    deDias.forEach(
        (dia, plano) -> {
          var linha = new Tabelas.PlanoDeDiasLinha();
          linha.item = item.valor();
          linha.alcance = alcance;
          linha.valeEm = dia.toString();
          preencher(linha, plano);
          planos.add(linha);
          etapas.addAll(roteiro(item, linha.grupo(), plano));
        });
  }

  private static List<Tabelas.EtapaLinha> roteiro(Id item, String grupo, PlanoDeItem plano) {
    return Colunas.linhas(item, grupo, Etapas.de(plano.etapas()));
  }

  @Override
  public void excluir(Id id) {
    banco.runInTransaction(
        () -> {
          banco.itens().excluir(id.valor());
          banco.itens().excluirPlanos(id.valor());
          banco.itens().excluirAndamentos(id.valor());
          banco.etapas().excluirDe(id.valor());
        });
  }

  private Item paraDominio(
      Tabelas.ItemLinha linha,
      List<Tabelas.PlanoDeDiasLinha> planos,
      List<Tabelas.AndamentoLinha> andamentos,
      List<Tabelas.EtapaLinha> etapas) {
    return new Item(
        Id.de(linha.id),
        Planos.reconstituir(
            plano(linha, Colunas.etapas(etapas, ROTEIRO).textos()),
            deDias(planos, Tabelas.PlanoDeDiasLinha.ATE, etapas),
            deDias(planos, Tabelas.PlanoDeDiasLinha.SO, etapas)),
        Colunas.data(linha.primeiraEm),
        Colunas.data(linha.ultimoDia),
        andamentos.stream()
            .map(andamento -> andamento(andamento, etapas))
            .collect(Collectors.toList()));
  }

  private Map<LocalDate, PlanoDeItem> deDias(
      List<Tabelas.PlanoDeDiasLinha> planos, String alcance, List<Tabelas.EtapaLinha> etapas) {
    return planos.stream()
        .filter(linha -> linha.alcance.equals(alcance))
        .collect(
            Collectors.toMap(
                linha -> Colunas.data(linha.valeEm),
                linha -> plano(linha, Colunas.etapas(etapas, linha.grupo()).textos())));
  }

  private PlanoDeItem plano(Tabelas.PlanoLinha linha, List<String> etapas) {
    return PlanoDeItem.de(TipoDeItem.valueOf(linha.tipo), new Titulo(linha.titulo))
            .quando(
                Quando.reconstituir(
                    Colunas.data(linha.dia),
                    Colunas.hora(linha.hora),
                    linha.madrugada,
                    id(linha.depoisDe),
                    Recorrencia.de(linha.recorrencia)))
            .avisando(Antecedencia.de(linha.notificacaoAntes, linha.alarmeAntes))
            .com(detalhes(linha))
            .comEtapas(etapas)
            .naRotina(id(linha.rotina));
  }

  private Id id(String coluna) {
    return coluna == null ? null : Id.de(coluna);
  }

  private Detalhes detalhes(Tabelas.PlanoLinha linha) {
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
    var linha = new Tabelas.ItemLinha();
    linha.id = item.id().valor();
    linha.ultimoDia = Colunas.texto(item.ultimoDia().orElse(null));
    linha.primeiraEm = Colunas.texto(item.primeiraEm().orElse(null));
    preencher(linha, item.plano());
    return linha;
  }

  private static void preencher(Tabelas.PlanoLinha linha, PlanoDeItem plano) {
    var detalhes = plano.detalhes();
    linha.tipo = plano.tipo().name();
    linha.titulo = plano.titulo().texto();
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

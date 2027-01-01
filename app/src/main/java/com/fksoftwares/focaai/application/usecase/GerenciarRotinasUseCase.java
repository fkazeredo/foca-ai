package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarRotinasPort;
import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.EstoqueRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class GerenciarRotinasUseCase implements GerenciarRotinasPort {
  private final RotinaRepositoryPort rotinas;
  private final ItemRepositoryPort itens;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;
  private final Estoques estoques;

  public GerenciarRotinasUseCase(
      RotinaRepositoryPort rotinas,
      ItemRepositoryPort itens,
      EstoqueRepositoryPort estoques,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.rotinas = rotinas;
    this.itens = itens;
    this.estoques = new Estoques(estoques, itens);
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public List<Rotina> listar() {
    return rotinas.todas().stream()
        .filter(rotina -> !rotina.terminou(hoje()))
        .collect(Collectors.toList());
  }

  @Override
  public Optional<Rotina> buscar(Id id) {
    return rotinas.buscar(id);
  }

  @Override
  public Id salvar(Id id, Titulo nome, Recorrencia dias, List<ItemDaRotina> novos) {
    var rotina =
        id == null ? Rotina.nova(nome, dias, ontem()) : exigir(id);
    if (id != null) rotina.revisar(nome, dias);
    transacao.executar(
        () -> {
          rotinas.salvar(rotina);
          excluirItens(rotina.id(), novos);
          for (var item : novos) salvar(item, rotina.id());
        });
    avisos.programar();
    return rotina.id();
  }

  @Override
  public void ligarEm(Id id, LocalDate dia, boolean ligada) {
    var rotina = exigir(id);
    rotina.ligarEm(dia, ligada);
    rotinas.salvar(rotina);
    avisos.programar();
  }

  @Override
  public Runnable excluir(Id id) {
    return tirar(id, item -> false, hoje());
  }

  @Override
  public Runnable encerrar(Id id, LocalDate dia) {
    return tirar(id, item -> item.terminou(dia) || item.temAntesDe(dia), dia);
  }

  /** @param fica os que têm passado para guardar. Sem nenhum, a rotina some por inteiro */
  private Runnable tirar(Id id, Predicate<Item> fica, LocalDate dia) {
    var rotina = exigir(id);
    var rotinaAntes = rotina.copia();
    var dela = itensDa(id);
    var antes = dela.stream().map(Item::copia).collect(Collectors.toList());
    var registros = new ArrayList<Registro>();
    transacao.executar(
        () -> {
          for (var item : dela) registros.addAll(tirar(item, fica.test(item), dia));
          if (dela.stream().anyMatch(fica)) {
            rotina.encerrar(dia);
            rotinas.salvar(rotina);
          } else rotinas.excluir(id);
        });
    avisos.programar();
    return () -> desfazer(rotinaAntes, antes, registros);
  }

  private List<Registro> tirar(Item item, boolean fica, LocalDate dia) {
    if (fica && item.terminou(dia)) return List.of();
    var agora = relogio.agora();
    var registro =
        fica ? item.encerrar(dia, agora) : item.registro(TipoDeRegistro.EXCLUIDO, dia, agora);
    if (fica) itens.salvar(item);
    else itens.excluir(item.id());
    historico.registrar(registro);
    return List.of(registro);
  }

  private void desfazer(Rotina rotina, List<Item> dela, List<Registro> registros) {
    transacao.executar(
        () -> {
          rotinas.salvar(rotina);
          for (var item : dela) itens.salvar(item);
          for (var registro : registros) historico.excluir(registro.id());
        });
    avisos.programar();
  }

  private List<Item> itensDa(Id rotina) {
    return itens.todos().stream()
        .filter(item -> item.plano().rotina().equals(Optional.of(rotina)))
        .collect(Collectors.toList());
  }

  /** O que saiu do formulário. O que já tinha terminado não aparece nele e fica guardado. */
  private void excluirItens(Id rotina, List<ItemDaRotina> menos) {
    var ficam =
        menos.stream().flatMap(item -> item.id().stream()).collect(Collectors.toSet());
    for (var item : itensDa(rotina))
      if (!ficam.contains(item.id()) && !item.terminou(hoje()))
        tirar(item, item.temAntesDe(hoje()), hoje());
  }

  private LocalDate hoje() {
    return relogio.agora().toLocalDate();
  }

  /** Cada item sabe o seu primeiro dia; um remédio desta madrugada ainda é da noite de ontem. */
  private LocalDate ontem() {
    return hoje().minusDays(1);
  }

  private void salvar(ItemDaRotina novo, Id rotina) {
    var existente = novo.id().flatMap(itens::buscar);
    var plano = novo.plano().naRotina(rotina).estreando(relogio.agora());
    var antes = existente.map(Item::copia).orElse(null);
    existente.ifPresent(item -> item.revisar(plano));
    var item = existente.orElseGet(() -> Item.novo(plano));
    itens.salvar(item);
    estoques.acompanhar(antes, item);
    anotar(item, existente.isEmpty() ? TipoDeRegistro.CRIADO : TipoDeRegistro.ALTERADO);
  }

  private void anotar(Item item, TipoDeRegistro tipo) {
    var agora = relogio.agora();
    historico.registrar(item.registro(tipo, agora.toLocalDate(), agora));
  }

  private Rotina exigir(Id id) {
    return rotinas
        .buscar(id)
        .orElseThrow(() -> new RegraVioladaException(Frase.ERRO_ROTINA_SUMIU));
  }
}

package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarRotinasPort;
import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class GerenciarRotinasUseCase implements GerenciarRotinasPort {
  private final RotinaRepositoryPort rotinas;
  private final ItemRepositoryPort itens;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public GerenciarRotinasUseCase(
      RotinaRepositoryPort rotinas,
      ItemRepositoryPort itens,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.rotinas = rotinas;
    this.itens = itens;
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public List<Rotina> listar() {
    return rotinas.todas();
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
  public void excluir(Id id) {
    transacao.executar(
        () -> {
          excluirItens(id, List.of());
          rotinas.excluir(id);
        });
    avisos.programar();
  }

  private void excluirItens(Id rotina, List<ItemDaRotina> menos) {
    var ficam =
        menos.stream().flatMap(item -> item.id().stream()).collect(Collectors.toSet());
    for (var item : itens.todos())
      if (item.plano().rotina().equals(Optional.of(rotina)) && !ficam.contains(item.id())) {
        anotar(item, TipoDeRegistro.EXCLUIDO);
        itens.excluir(item.id());
      }
  }

  /** Cada item sabe o seu primeiro dia; um remédio desta madrugada ainda é da noite de ontem. */
  private LocalDate ontem() {
    return relogio.agora().toLocalDate().minusDays(1);
  }

  private void salvar(ItemDaRotina novo, Id rotina) {
    var existente = novo.id().flatMap(itens::buscar);
    var plano = novo.plano().naRotina(rotina).estreando(relogio.agora());
    existente.ifPresent(item -> item.revisar(plano));
    var item = existente.orElseGet(() -> Item.novo(plano));
    itens.salvar(item);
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

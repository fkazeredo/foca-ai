package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Resposta para "o que você precisa agora?", só com o que já está no dia da pessoa. */
public final class Ajuda {
  private final Hoje hoje;
  private final Replanejamento plano;
  private final List<ItemDoDia> tarefas;
  private final Texto passo;

  /**
   * @param tarefas as que dá para fazer agora, da que vem primeiro para a última
   * @param passo o primeiro passo da primeira delas; nulo quando não há nenhuma
   */
  public Ajuda(Hoje hoje, Replanejamento plano, List<ItemDoDia> tarefas, Texto passo) {
    this.hoje = hoje;
    this.plano = plano;
    this.tarefas = List.copyOf(tarefas);
    this.passo = passo;
  }

  public LocalDateTime agora() {
    return hoje.agora();
  }

  public Optional<LocalDateTime> livreAte() {
    return hoje.livreAte();
  }

  /** O que termina o tempo livre. */
  public Optional<ItemDoDia> proximoMarcado() {
    return hoje.daquiParaFrente().stream()
        .filter(item -> item.tipo().interrompeOTempoLivre())
        .filter(item -> item.comeca().orElseThrow().isAfter(agora()))
        .findFirst();
  }

  public Optional<ItemDoDia> comecar() {
    return tarefas.stream().findFirst();
  }

  public Optional<Texto> passo() {
    return Optional.ofNullable(passo);
  }

  public List<ItemDoDia> tarefas() {
    return tarefas;
  }

  public boolean cabeAgora(ItemDoDia item) {
    return plano.cabeAgora(item);
  }

  public long quantasCabem() {
    return tarefas.stream().filter(this::cabeAgora).count();
  }

  public Optional<SessaoDeFoco> sessao() {
    return hoje.sessao();
  }

  /** A tarefa em foco ou a que ficou com uma anotação de onde parou. */
  public Optional<ItemDoDia> retomar() {
    var emFoco = sessao().flatMap(sessao -> sessao.alvo().item());
    return tarefas.stream()
        .filter(item -> emFoco.filter(item.id()::equals).isPresent())
        .findFirst()
        .or(
            () ->
                tarefas.stream()
                    .filter(item -> !item.item().pista(item.dia()).isEmpty())
                    .findFirst());
  }

  /** O que dá para encerrar quando a pessoa não consegue parar. */
  public List<ItemDoDia> lazer() {
    return hoje.dia().itens().stream()
        .filter(item -> item.tipo() == TipoDeItem.LAZER && item.aberto())
        .collect(Collectors.toList());
  }

  public boolean naRua() {
    return hoje.naRua();
  }

  /** Minutos já ocupados por compromissos daqui até o fim do dia. */
  public long minutosMarcados() {
    return hoje.daquiParaFrente().stream()
        .filter(item -> item.tipo().ocupaTempo() && item.termina().isPresent())
        .mapToLong(
            item ->
                Duration.between(item.comeca().orElseThrow(), item.termina().orElseThrow())
                    .toMinutes())
        .sum();
  }

  public int deOutrosDias() {
    return hoje.deAntes().size();
  }

  public boolean poucaEnergia() {
    return hoje.poucaEnergia();
  }
}

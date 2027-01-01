package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.out.EstoqueRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.domain.estoque.Estoque;
import com.fksoftwares.focaai.domain.item.Dose;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.Porcao;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Mantém doses e estoques em dia enquanto os itens mudam. Quem chama abre a transação. */
final class Estoques {
  private final EstoqueRepositoryPort estoques;
  private final ItemRepositoryPort itens;

  Estoques(EstoqueRepositoryPort estoques, ItemRepositoryPort itens) {
    this.estoques = estoques;
    this.itens = itens;
  }

  void tomar(Item item, LocalDate dia) {
    mexer(item, (estoque, porcao) -> estoque.tomar(porcao, dia));
  }

  void devolver(Item item, LocalDate dia) {
    mexer(item, (estoque, porcao) -> estoque.devolver(porcao, dia));
  }

  private void mexer(Item item, BiFunction<Estoque, Porcao, Estoque> conta) {
    for (var porcao : dose(item).porcoes())
      estoques
          .buscar(Estoque.chave(item.titulo(), porcao.miligramas()))
          .ifPresent(estoque -> estoques.salvar(conta.apply(estoque, porcao)));
  }

  /**
   * A dose dita em um item vale para todos os de mesmo nome que ainda não têm uma. Mudar a dose
   * muda também a do item equivalente de cada rotina, a não ser que ele já tivesse outra.
   *
   * @param antes como o item era, ou nulo se ele é novo
   */
  void acompanhar(Item antes, Item depois) {
    if (antes == null) herdar(depois);
    if (depois.tipo() == TipoDeItem.REMEDIO && dose(depois).informada()) {
      if (antes != null) renomear(antes, depois);
      var anterior = antes == null ? Dose.nenhuma() : dose(antes);
      var outros = deMesmoNome(depois);
      var equivalentes = equivalentes(depois, outros);
      for (var outro : outros)
        if (!dose(outro).informada()
            || (equivalentes.contains(outro) && dose(outro).equals(anterior))) {
          outro.tomar(dose(depois));
          itens.salvar(outro);
        }
    }
    if (antes != null) descartarSemUso(antes);
  }

  /**
   * O mesmo remédio em outra rotina. Dois na mesma rotina são doses diferentes do dia, como a da
   * manhã e a da noite: por isso, de cada rotina, só conta o de hora mais próxima.
   */
  private Collection<Item> equivalentes(Item item, List<Item> outros) {
    return outros.stream()
        .filter(outro -> !outro.plano().rotina().equals(item.plano().rotina()))
        .collect(
            Collectors.toMap(
                outro -> outro.plano().rotina(),
                Function.identity(),
                BinaryOperator.minBy(Comparator.comparing(outro -> distancia(item, outro)))))
        .values();
  }

  private static Duration distancia(Item um, Item outro) {
    return Duration.between(hora(um), hora(outro)).abs();
  }

  private static LocalTime hora(Item item) {
    return item.plano().quando().hora().orElse(LocalTime.NOON);
  }

  /** Quem anota de novo um remédio que já existe não precisa repetir a dose. */
  private void herdar(Item novo) {
    if (novo.tipo() != TipoDeItem.REMEDIO || dose(novo).informada()) return;
    deMesmoNome(novo).stream()
        .filter(outro -> dose(outro).informada())
        .findFirst()
        .ifPresent(
            outro -> {
              novo.tomar(dose(outro));
              itens.salvar(novo);
            });
  }

  private void renomear(Item antes, Item depois) {
    if (Estoque.nomeIgual(antes.titulo()).equals(Estoque.nomeIgual(depois.titulo()))) return;
    for (var porcao : dose(depois).porcoes()) {
      var chave = Estoque.chave(depois.titulo(), porcao.miligramas());
      if (estoques.buscar(chave).isPresent()) continue;
      estoques
          .buscar(Estoque.chave(antes.titulo(), porcao.miligramas()))
          .ifPresent(estoque -> estoques.salvar(estoque.chamado(depois.titulo())));
    }
  }

  private void descartarSemUso(Item antes) {
    var emUso =
        itens.todos().stream()
            .flatMap(
                item ->
                    dose(item).porcoes().stream()
                        .map(porcao -> Estoque.chave(item.titulo(), porcao.miligramas())))
            .collect(Collectors.toSet());
    for (var porcao : dose(antes).porcoes()) {
      var chave = Estoque.chave(antes.titulo(), porcao.miligramas());
      if (!emUso.contains(chave)) estoques.excluir(chave);
    }
  }

  private List<Item> deMesmoNome(Item item) {
    var nome = Estoque.nomeIgual(item.titulo());
    return itens.todos().stream()
        .filter(outro -> outro.tipo() == TipoDeItem.REMEDIO && !outro.id().equals(item.id()))
        .filter(outro -> Estoque.nomeIgual(outro.titulo()).equals(nome))
        .collect(Collectors.toList());
  }

  private static Dose dose(Item item) {
    return item.plano().detalhes().dose();
  }
}

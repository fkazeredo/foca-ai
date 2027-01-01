package com.fksoftwares.focaai.domain.estoque;

import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.Porcao;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Segue os dias das rotinas para dizer quando cada estoque acaba. */
public final class PrevisaoDeEstoqueService {
  public static final int DIAS_A_FRENTE = 120;

  /** Um remédio esquecido por mais tempo do que isso deixou de ser tomado. */
  private static final int DIAS_PARA_TRAS = 30;

  /** Os que acabam antes vêm primeiro. O que nenhum item usa fica de fora. */
  public List<Previsao> prever(
      List<Estoque> estoques, List<Item> itens, Rotinas rotinas, LocalDate hoje) {
    var comDose =
        itens.stream()
            .filter(item -> item.plano().detalhes().dose().informada())
            .filter(item -> !item.terminou(hoje))
            .collect(Collectors.toList());
    var porChave =
        estoques.stream().collect(Collectors.toMap(Estoque::chave, Function.identity()));
    var previsoes = new ArrayList<Previsao>();
    for (var estoque : usados(comDose, porChave))
      previsoes.add(prever(estoque, comDose, rotinas, hoje));
    previsoes.sort(Comparator.comparing(previsao -> previsao.falta().orElse(LocalDate.MAX)));
    return previsoes;
  }

  private List<Estoque> usados(List<Item> itens, Map<String, Estoque> estoques) {
    return itens.stream()
        .flatMap(
            item ->
                item.plano().detalhes().dose().porcoes().stream()
                    .map(porcao -> Estoque.chave(item.titulo(), porcao.miligramas())))
        .distinct()
        .filter(estoques::containsKey)
        .map(estoques::get)
        .collect(Collectors.toList());
  }

  private Previsao prever(Estoque estoque, List<Item> itens, Rotinas rotinas, LocalDate hoje) {
    int resta = estoque.resta();
    int semResposta = 0;
    var desde = hoje.minusDays(DIAS_PARA_TRAS);
    if (!estoque.contadoEm().isBefore(desde)) desde = estoque.contadoEm().plusDays(1);
    for (var dia = desde; dia.isBefore(hoje); dia = dia.plusDays(1))
      for (var item : itens) {
        int unidades = noDia(estoque, item, rotinas, dia);
        if (unidades > 0) semResposta++;
        resta -= unidades;
      }
    LocalDate falta = null;
    for (int i = 0; i < DIAS_A_FRENTE && falta == null; i++) {
      var dia = hoje.plusDays(i);
      int precisa = itens.stream().mapToInt(item -> noDia(estoque, item, rotinas, dia)).sum();
      if (precisa > 0 && precisa > resta) falta = dia;
      resta -= precisa;
    }
    return new Previsao(estoque, falta, semResposta);
  }

  /** Quantos o item ainda vai tirar deste estoque no dia. */
  private int noDia(Estoque estoque, Item item, Rotinas rotinas, LocalDate dia) {
    return porcao(estoque, item)
        .filter(porcao -> item.pendente(dia, rotinas))
        .map(Porcao::unidades)
        .orElse(0);
  }

  private Optional<Porcao> porcao(Estoque estoque, Item item) {
    return item.plano().detalhes().dose().porcoes().stream()
        .filter(
            porcao ->
                Estoque.chave(item.titulo(), porcao.miligramas()).equals(estoque.chave()))
        .findFirst();
  }
}

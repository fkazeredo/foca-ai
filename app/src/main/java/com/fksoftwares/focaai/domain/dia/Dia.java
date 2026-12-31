package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalLong;
import java.util.stream.Collectors;

/** Tudo o que pertence a uma data, vindo de três agregados diferentes. */
public final class Dia {
  private final LocalDate data;
  private final List<ItemDoDia> itens;
  private final List<Compromisso> compromissos;

  public Dia(
      LocalDate data, List<Tarefa> tarefas, List<Rotina> rotinas, List<Compromisso> compromissos) {
    this.data = data;
    this.compromissos =
        compromissos.stream()
            .filter(compromisso -> compromisso.ocorre(data))
            .sorted(Comparator.comparing(compromisso -> compromisso.comecaEm(data)))
            .collect(Collectors.toList());
    var lista = new ArrayList<ItemDoDia>();
    for (var tarefa : tarefas) if (pertence(tarefa)) lista.add(item(tarefa));
    for (var rotina : rotinas) if (rotina.acontece(data)) lista.add(item(rotina));
    for (var compromisso : this.compromissos) lista.add(item(compromisso));
    lista.sort(
        Comparator.comparing((ItemDoDia item) -> item.comeca().orElse(data.plusDays(1).atStartOfDay()))
            .thenComparing(ItemDoDia::prioridade));
    this.itens = List.copyOf(lista);
  }

  private boolean pertence(Tarefa tarefa) {
    var dia = tarefa.concluidaEm().map(LocalDateTime::toLocalDate).or(tarefa.plano()::dia);
    return dia.filter(data::equals).isPresent();
  }

  private ItemDoDia item(Tarefa tarefa) {
    var comeca = tarefa.plano().hora().map(data::atTime).orElse(null);
    int minutos = tarefa.plano().minutosEstimados();
    return new ItemDoDia(
        ItemDoDia.Tipo.TAREFA,
        tarefa.id(),
        data,
        tarefa.titulo(),
        comeca,
        comeca == null || minutos == 0 ? null : comeca.plusMinutes(minutos),
        null,
        tarefa.proximoPasso().orElse(null),
        tarefa.plano().prioridade(),
        tarefa.fixada(),
        !tarefa.aberta());
  }

  private ItemDoDia item(Rotina rotina) {
    var comeca = rotina.horario(data).map(data::atTime).orElse(null);
    int minutos = rotina.plano().minutosEstimados();
    return new ItemDoDia(
        ItemDoDia.Tipo.ROTINA,
        rotina.id(),
        data,
        rotina.titulo(),
        comeca,
        comeca == null || minutos == 0 ? null : comeca.plusMinutes(minutos),
        null,
        rotina.proximoPasso(data).orElse(null),
        Prioridade.NORMAL,
        false,
        !rotina.pendente(data));
  }

  private ItemDoDia item(Compromisso compromisso) {
    return new ItemDoDia(
        ItemDoDia.Tipo.COMPROMISSO,
        compromisso.id(),
        data,
        compromisso.titulo(),
        compromisso.comecaEm(data),
        compromisso.terminaEm(data),
        compromisso.plano().minutosDeTrajeto() == 0 ? null : compromisso.saiEm(data),
        null,
        Prioridade.ESSENCIAL,
        false,
        false);
  }

  public LocalDate data() {
    return data;
  }

  public List<ItemDoDia> itens() {
    return itens;
  }

  public List<ItemDoDia> comHora() {
    return itens.stream().filter(item -> item.comeca().isPresent()).collect(Collectors.toList());
  }

  /** Vazio quando não há mais nada marcado. Zero quando já é hora de se preparar. */
  public OptionalLong minutosLivres(LocalDateTime agora) {
    return compromissos.stream()
        .filter(compromisso -> compromisso.terminaEm(data).isAfter(agora))
        .mapToLong(compromisso -> ate(agora, compromisso.preparaEm(data)))
        .findFirst();
  }

  private long ate(LocalDateTime agora, LocalDateTime limite) {
    return Math.max(0, Duration.between(agora.truncatedTo(ChronoUnit.MINUTES), limite).toMinutes());
  }

  /** Compromissos que se sobrepõem, em pares, na ordem do dia. */
  public List<List<String>> conflitos() {
    var pares = new ArrayList<List<String>>();
    for (int i = 0; i < compromissos.size(); i++)
      for (int j = i + 1; j < compromissos.size(); j++)
        if (compromissos.get(i).conflitaCom(compromissos.get(j), data))
          pares.add(List.of(compromissos.get(i).titulo(), compromissos.get(j).titulo()));
    return pares;
  }
}

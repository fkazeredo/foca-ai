package com.fksoftwares.focaai.domain.relatorio;

import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.Planejado;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Junta o plano de cada dia ao que aconteceu. Conta e compara, sem dar nota nem dizer por quê. Um
 * dia sem nenhum registro fica fora da conta: pode ter sido um dia sem usar o app.
 */
public final class Relatorio {
  private final Periodo periodo;
  private final List<Registro> registros;
  private final List<Vivido> vividos;
  private final Set<LocalDate> comRegistro;

  private Relatorio(
      Periodo periodo,
      List<Registro> registros,
      List<Vivido> vividos,
      Set<LocalDate> comRegistro) {
    this.periodo = periodo;
    this.registros = registros;
    this.vividos = vividos;
    this.comRegistro = comRegistro;
  }

  /**
   * @param planejados o plano dos dias do período, inclusive o de hoje até agora
   * @param registros os do período e os de depois: o que ficou de um dia pode ser feito em outro
   * @param desde o primeiro dia com o plano gravado
   */
  public static Relatorio de(
      Periodo periodo,
      List<Planejado> planejados,
      List<Registro> registros,
      Optional<LocalDate> desde) {
    var doPeriodo =
        registros.stream()
            .filter(registro -> periodo.contem(registro.doDia()))
            .sorted(Comparator.comparing(Registro::quando))
            .collect(Collectors.toList());
    var comRegistro =
        doPeriodo.stream()
            .filter(registro -> registro.tipo().aparece())
            .map(Registro::doDia)
            .collect(Collectors.toSet());
    var vividos = new ArrayList<Vivido>();
    var usados = new HashSet<Id>();
    for (var plano : planejados) {
      if (!periodo.contem(plano.dia()) || !comRegistro.contains(plano.dia())) continue;
      var dele = sobre(plano, registros);
      for (var registro : dele) usados.add(registro.id());
      vividos.add(new Vivido(plano, true, dele));
    }
    for (var registro : doPeriodo)
      if (registro.tipo().encerra()
          && registro.tipo() != TipoDeRegistro.COMPRA_FEITA
          && !usados.contains(registro.id()))
        vividos.add(
            new Vivido(
                Planejado.semPlano(registro), saiuDoPlano(registro, desde), List.of(registro)));
    return new Relatorio(periodo, doPeriodo, vividos, comRegistro);
  }

  /** Abandonar apaga o item antes de o dia fechar, mas ele estava no plano. */
  private static boolean saiuDoPlano(Registro registro, Optional<LocalDate> desde) {
    return registro.tipo() == TipoDeRegistro.ABANDONADO
        && desde.filter(inicio -> !registro.doDia().isBefore(inicio)).isPresent();
  }

  /** O que não se repete é o mesmo compromisso, mesmo que a resposta venha em outro dia. */
  private static List<Registro> sobre(Planejado plano, List<Registro> registros) {
    return registros.stream()
        .filter(registro -> registro.referencia().equals(Optional.of(plano.item())))
        .filter(
            registro ->
                plano.repete()
                    ? registro.doDia().equals(plano.dia())
                    : !registro.doDia().isBefore(plano.dia()))
        .sorted(Comparator.comparing(Registro::quando))
        .collect(Collectors.toList());
  }

  public Periodo periodo() {
    return periodo;
  }

  public List<Vivido> vividos() {
    return vividos;
  }

  /** Inclui o que foi feito antes de o plano começar a ser gravado. */
  public int feitos() {
    return (int) vividos.stream().filter(Vivido::feito).count();
  }

  public Contagem contagem() {
    return contar(vivido -> true);
  }

  public Contagem contagemDe(LocalDate inicio, LocalDate fim) {
    return contar(
        vivido -> !vivido.plano().dia().isBefore(inicio) && !vivido.plano().dia().isAfter(fim));
  }

  /** Pela hora prevista: [de, ate). Passar da meia-noite também serve. */
  public Contagem contagemEntre(LocalTime de, LocalTime ate) {
    return contar(
        vivido ->
            vivido
                .plano()
                .previsto()
                .map(hora -> hora.toLocalTime())
                .filter(hora -> !hora.isBefore(de) && (ate.equals(LocalTime.MIN) || hora.isBefore(ate)))
                .isPresent());
  }

  private Contagem contar(Predicate<Vivido> criterio) {
    return Contagem.de(
        vividos.stream()
            .filter(Vivido::planejado)
            .filter(criterio)
            .collect(Collectors.toList()));
  }

  public int diasComRegistro() {
    return comRegistro.size();
  }

  public Map<Desfecho, Long> desfechos() {
    return vividos.stream()
        .filter(Vivido::planejado)
        .collect(Collectors.groupingBy(Vivido::desfecho, Collectors.counting()));
  }

  public Map<String, List<Vivido>> porRotina() {
    return agrupar(vivido -> vivido.plano().rotina(), vivido -> !vivido.plano().rotina().isEmpty());
  }

  /** Do mais frequente para o menos. */
  public Map<String, List<Vivido>> porItem() {
    return agrupar(vivido -> vivido.plano().titulo(), vivido -> true);
  }

  public Map<String, List<Vivido>> porItemDe(String assunto) {
    return agrupar(
        vivido -> vivido.plano().titulo(), vivido -> vivido.plano().assunto().equals(assunto));
  }

  private Map<String, List<Vivido>> agrupar(
      Function<Vivido, String> chave, Predicate<Vivido> criterio) {
    return vividos.stream()
        .filter(Vivido::planejado)
        .filter(criterio)
        .collect(Collectors.groupingBy(chave))
        .entrySet()
        .stream()
        .sorted(
            Comparator.comparing((Map.Entry<String, List<Vivido>> grupo) -> -grupo.getValue().size())
                .thenComparing(Map.Entry::getKey))
        .collect(
            Collectors.toMap(
                Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
  }

  public static Contagem contagemDe(Collection<Vivido> itens) {
    return Contagem.de(itens);
  }

  public static int quantos(Collection<Vivido> itens, Desfecho desfecho) {
    return (int) itens.stream().filter(vivido -> vivido.desfecho() == desfecho).count();
  }

  public static int adiamentos(Collection<Vivido> itens) {
    return itens.stream().mapToInt(Vivido::adiamentos).sum();
  }

  public int quantos(TipoDeRegistro tipo) {
    return (int) dos(tipo).count();
  }

  public long segundos(TipoDeRegistro tipo) {
    return dos(tipo).mapToLong(Registro::segundos).sum();
  }

  public Dinheiro valor(TipoDeRegistro tipo) {
    return dos(tipo).map(Registro::valor).reduce(Dinheiro.ZERO, Dinheiro::somar);
  }

  private Stream<Registro> dos(TipoDeRegistro tipo) {
    return registros.stream().filter(registro -> registro.tipo() == tipo);
  }

  /** As horas em que a pessoa respondeu "feito" a itens deste tipo, como deitar e levantar. */
  public List<LocalTime> horasDe(String assunto) {
    return dos(TipoDeRegistro.FEITO)
        .filter(registro -> registro.assunto().equals(assunto))
        .map(registro -> registro.quando().toLocalTime())
        .collect(Collectors.toList());
  }

  /** Segundos de foco em cada tarefa, com o título do último registro. */
  public Map<Id, Long> focoPorItem() {
    return dos(TipoDeRegistro.FOCO)
        .filter(registro -> registro.referencia().isPresent())
        .collect(
            Collectors.groupingBy(
                registro -> registro.referencia().orElseThrow(),
                LinkedHashMap::new,
                Collectors.summingLong(Registro::segundos)));
  }
}

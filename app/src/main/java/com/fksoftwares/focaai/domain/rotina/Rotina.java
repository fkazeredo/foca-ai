package com.fksoftwares.focaai.domain.rotina;

import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Um conjunto de itens que vale em certos dias. Várias podem valer no mesmo dia. */
public final class Rotina {
  private final Id id;
  private Titulo nome;
  private Recorrencia dias;
  private final LocalDate inicio;
  private final Map<LocalDate, Boolean> excecoes;

  public Rotina(
      Id id, Titulo nome, Recorrencia dias, LocalDate inicio, Map<LocalDate, Boolean> excecoes) {
    this.id = Objects.requireNonNull(id);
    this.nome = Objects.requireNonNull(nome);
    this.dias = Objects.requireNonNull(dias);
    this.inicio = Objects.requireNonNull(inicio);
    this.excecoes = new TreeMap<>(excecoes);
  }

  /** Sem dias escolhidos, a rotina só vale quando a pessoa liga. */
  public static Rotina nova(Titulo nome, Recorrencia dias, LocalDate hoje) {
    return new Rotina(Id.novo(), nome, dias, hoje, Map.of());
  }

  public boolean vale(LocalDate dia) {
    var excecao = excecoes.get(dia);
    return excecao == null ? previstaEm(dia) : excecao;
  }

  /** Muda um dia só. O resto da rotina continua igual. */
  public void ligarEm(LocalDate dia, boolean ligada) {
    if (ligada == previstaEm(dia)) excecoes.remove(dia);
    else excecoes.put(dia, ligada);
  }

  public void comoDeCostume(LocalDate dia) {
    excecoes.remove(dia);
  }

  public boolean costumaValer(DayOfWeek dia) {
    return dias.todoDia() || dias.dias().contains(dia);
  }

  public boolean desligadaEm(LocalDate dia) {
    return previstaEm(dia) && !vale(dia);
  }

  private boolean previstaEm(LocalDate dia) {
    return dias.repete() && dias.ocorre(inicio, dia);
  }

  public void revisar(Titulo novoNome, Recorrencia novosDias) {
    nome = Objects.requireNonNull(novoNome);
    dias = Objects.requireNonNull(novosDias);
  }

  public Id id() {
    return id;
  }

  public Titulo nome() {
    return nome;
  }

  public Recorrencia dias() {
    return dias;
  }

  public LocalDate inicio() {
    return inicio;
  }

  public Map<LocalDate, Boolean> excecoes() {
    return Map.copyOf(excecoes);
  }
}

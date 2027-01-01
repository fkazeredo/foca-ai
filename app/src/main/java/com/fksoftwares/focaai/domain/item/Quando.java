package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Madrugada;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;

/** Dia e hora de um item. Os dois são opcionais: sem dia, ele espera; sem hora, é "quando der". */
public final class Quando {
  private static final Quando SEM_DATA = new Quando(null, null, false, null, Recorrencia.nenhuma());

  private final LocalDate dia;
  private final LocalTime hora;
  private final boolean madrugada;
  private final Id depoisDe;
  private final Recorrencia recorrencia;

  private Quando(
      LocalDate dia, LocalTime hora, boolean madrugada, Id depoisDe, Recorrencia recorrencia) {
    exigir(hora == null || dia != null, Frase.ERRO_DIA_ANTES_DA_HORA);
    exigir(!recorrencia.repete() || dia != null, Frase.ERRO_INICIO_DA_REPETICAO);
    exigir(depoisDe == null || hora != null, Frase.ERRO_HORA_PREVISTA);
    this.dia = dia;
    this.hora = hora;
    this.madrugada = madrugada && Madrugada.pode(hora);
    this.depoisDe = depoisDe;
    this.recorrencia = recorrencia;
  }

  public static Quando semData() {
    return SEM_DATA;
  }

  public static Quando noDia(LocalDate dia) {
    return new Quando(Objects.requireNonNull(dia), null, false, null, Recorrencia.nenhuma());
  }

  public static Quando em(LocalDate data, LocalTime hora) {
    return new Quando(data, hora, false, null, Recorrencia.nenhuma());
  }

  public static Quando reconstituir(
      LocalDate dia, LocalTime hora, boolean madrugada, Id depoisDe, Recorrencia recorrencia) {
    return new Quando(dia, hora, madrugada, depoisDe, recorrencia);
  }

  /**
   * A pessoa diz que a hora é a madrugada que fecha o dia: dormir na sexta à 1:00 toca no sábado,
   * e continua sendo a última coisa da sexta. Não vale para a tarde e a noite.
   */
  public Quando deMadrugada(boolean sim) {
    return new Quando(dia, hora, sim, depoisDe, recorrencia);
  }

  /** A hora continua valendo como previsão até o outro item terminar. */
  public Quando depoisDe(Id outro) {
    return new Quando(dia, hora, madrugada, outro, recorrencia);
  }

  public Quando repetindo(Recorrencia nova) {
    return new Quando(dia, hora, madrugada, depoisDe, nova);
  }

  Quando noOutroDia(LocalDate novo) {
    return new Quando(novo, hora, madrugada, null, recorrencia);
  }

  Quando desde(LocalDate novo) {
    return new Quando(novo, hora, madrugada, depoisDe, recorrencia);
  }

  /** A hora é esta; o começo e a repetição, os do outro. */
  Quando nosDiasDe(Quando outro) {
    return new Quando(outro.dia, hora, madrugada, depoisDe, outro.recorrencia);
  }

  boolean mesmaHora(Quando outro) {
    return Objects.equals(hora, outro.hora) && madrugada == outro.madrugada;
  }

  /** Quando acontece, no calendário, o que pertence a este dia. */
  public Optional<LocalDateTime> momento(LocalDate noDia) {
    if (hora == null) return Optional.empty();
    return Optional.of((madrugada ? noDia.plusDays(1) : noDia).atTime(hora));
  }

  public boolean espera(Id outro) {
    return outro.equals(depoisDe);
  }

  public Optional<LocalDate> dia() {
    return Optional.ofNullable(dia);
  }

  public Optional<LocalTime> hora() {
    return Optional.ofNullable(hora);
  }

  public boolean madrugada() {
    return madrugada;
  }

  public Optional<Id> depoisDe() {
    return Optional.ofNullable(depoisDe);
  }

  public Recorrencia recorrencia() {
    return recorrencia;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Quando
        && mesmaHora((Quando) outro)
        && Objects.equals(dia, ((Quando) outro).dia)
        && Objects.equals(depoisDe, ((Quando) outro).depoisDe)
        && recorrencia.equals(((Quando) outro).recorrencia);
  }

  @Override
  public int hashCode() {
    return Objects.hash(dia, hora, madrugada, depoisDe, recorrencia);
  }
}

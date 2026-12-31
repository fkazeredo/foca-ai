package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;

/** Dia e hora de um item. Os dois são opcionais: sem dia, ele espera; sem hora, é "quando der". */
public final class Quando {
  private static final Quando SEM_DATA = new Quando(null, null, null, Recorrencia.nenhuma());

  private final LocalDate dia;
  private final LocalTime hora;
  private final Id depoisDe;
  private final Recorrencia recorrencia;

  private Quando(LocalDate dia, LocalTime hora, Id depoisDe, Recorrencia recorrencia) {
    exigir(hora == null || dia != null, Frase.ERRO_DIA_ANTES_DA_HORA);
    exigir(!recorrencia.repete() || dia != null, Frase.ERRO_INICIO_DA_REPETICAO);
    exigir(depoisDe == null || hora != null, Frase.ERRO_HORA_PREVISTA);
    this.dia = dia;
    this.hora = hora;
    this.depoisDe = depoisDe;
    this.recorrencia = recorrencia;
  }

  public static Quando semData() {
    return SEM_DATA;
  }

  public static Quando noDia(LocalDate dia) {
    return new Quando(Objects.requireNonNull(dia), null, null, Recorrencia.nenhuma());
  }

  /** Recebe a data do calendário; a madrugada passa a pertencer à noite anterior. */
  public static Quando em(LocalDate data, LocalTime hora) {
    return new Quando(Virada.dia(data, hora), hora, null, Recorrencia.nenhuma());
  }

  public static Quando reconstituir(
      LocalDate dia, LocalTime hora, Id depoisDe, Recorrencia recorrencia) {
    return new Quando(dia, hora, depoisDe, recorrencia);
  }

  /** A hora continua valendo como previsão até o outro item terminar. */
  public Quando depoisDe(Id outro) {
    return new Quando(dia, hora, outro, recorrencia);
  }

  public Quando repetindo(Recorrencia nova) {
    return new Quando(dia, hora, depoisDe, nova);
  }

  Quando noOutroDia(LocalDate novo) {
    return new Quando(novo, hora, null, recorrencia);
  }

  Optional<LocalDateTime> momento(LocalDate noDia) {
    return hora == null ? Optional.empty() : Optional.of(Virada.momento(noDia, hora));
  }

  boolean espera(Id outro) {
    return outro.equals(depoisDe);
  }

  public Optional<LocalDate> dia() {
    return Optional.ofNullable(dia);
  }

  /** O dia como aparece no calendário. */
  public Optional<LocalDate> data() {
    return dia().map(d -> hora == null ? d : Virada.momento(d, hora).toLocalDate());
  }

  public Optional<LocalTime> hora() {
    return Optional.ofNullable(hora);
  }

  public Optional<Id> depoisDe() {
    return Optional.ofNullable(depoisDe);
  }

  public Recorrencia recorrencia() {
    return recorrencia;
  }
}

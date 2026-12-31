package com.fksoftwares.focaai.domain.tarefa;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** O que se pretende fazer. Só o título é obrigatório. */
public final class PlanoDeTarefa {
  private final Titulo titulo;
  private final LocalDate dia;
  private final LocalTime hora;
  private final int minutosEstimados;
  private final Prioridade prioridade;
  private final List<String> etapas;
  private final ModoDeAviso aviso;

  public PlanoDeTarefa(
      Titulo titulo,
      LocalDate dia,
      LocalTime hora,
      int minutosEstimados,
      Prioridade prioridade,
      List<String> etapas,
      ModoDeAviso aviso) {
    exigir(hora == null || dia != null, "Escolha o dia antes da hora");
    exigir(hora != null || !aviso.avisa(), "Escolha a hora do aviso");
    exigir(minutosEstimados >= 0 && minutosEstimados <= 1440, "Use uma duração de até 24 horas");
    this.titulo = Objects.requireNonNull(titulo);
    this.dia = dia;
    this.hora = hora;
    this.minutosEstimados = minutosEstimados;
    this.prioridade = Objects.requireNonNull(prioridade);
    this.etapas = List.copyOf(etapas);
    this.aviso = aviso;
  }

  public static PlanoDeTarefa somente(Titulo titulo) {
    return new PlanoDeTarefa(
        titulo, null, null, 0, Prioridade.NORMAL, List.of(), ModoDeAviso.SILENCIO);
  }

  PlanoDeTarefa noDia(LocalDate novoDia) {
    return new PlanoDeTarefa(titulo, novoDia, hora, minutosEstimados, prioridade, etapas, aviso);
  }

  PlanoDeTarefa durando(int minutos) {
    return new PlanoDeTarefa(titulo, dia, hora, minutos, prioridade, etapas, aviso);
  }

  public Titulo titulo() {
    return titulo;
  }

  public Optional<LocalDate> dia() {
    return Optional.ofNullable(dia);
  }

  public Optional<LocalTime> hora() {
    return Optional.ofNullable(hora);
  }

  public int minutosEstimados() {
    return minutosEstimados;
  }

  public Prioridade prioridade() {
    return prioridade;
  }

  public List<String> etapas() {
    return etapas;
  }

  public ModoDeAviso aviso() {
    return aviso;
  }
}

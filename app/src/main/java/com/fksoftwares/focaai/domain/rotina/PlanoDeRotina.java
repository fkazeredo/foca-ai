package com.fksoftwares.focaai.domain.rotina;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class PlanoDeRotina {
  private final Titulo titulo;
  private final LocalDate inicio;
  private final Recorrencia recorrencia;
  private final Gatilho gatilho;
  private final int minutosEstimados;
  private final List<String> etapas;
  private final ModoDeAviso aviso;

  public PlanoDeRotina(
      Titulo titulo,
      LocalDate inicio,
      Recorrencia recorrencia,
      Gatilho gatilho,
      int minutosEstimados,
      List<String> etapas,
      ModoDeAviso aviso) {
    exigir(recorrencia.repete(), "Escolha em que dias a rotina acontece");
    exigir(
        !aviso.avisa() || gatilho.hora().isPresent() || gatilho.origem().isPresent(),
        "Escolha a hora do aviso");
    exigir(minutosEstimados >= 0 && minutosEstimados <= 1440, "Use uma duração de até 24 horas");
    this.titulo = Objects.requireNonNull(titulo);
    this.inicio = Objects.requireNonNull(inicio);
    this.recorrencia = recorrencia;
    this.gatilho = gatilho;
    this.minutosEstimados = minutosEstimados;
    this.etapas = List.copyOf(etapas);
    this.aviso = aviso;
  }

  public Titulo titulo() {
    return titulo;
  }

  public LocalDate inicio() {
    return inicio;
  }

  public Recorrencia recorrencia() {
    return recorrencia;
  }

  public Gatilho gatilho() {
    return gatilho;
  }

  public int minutosEstimados() {
    return minutosEstimados;
  }

  public List<String> etapas() {
    return etapas;
  }

  public ModoDeAviso aviso() {
    return aviso;
  }
}

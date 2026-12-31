package com.fksoftwares.focaai.domain.agenda;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public final class PlanoDeCompromisso {
  private final Titulo titulo;
  private final LocalDate dia;
  private final LocalTime comeca;
  private final LocalTime termina;
  private final Recorrencia recorrencia;
  private final int minutosDePreparo;
  private final int minutosDeTrajeto;
  private final int minutosDeAntecedencia;
  private final ModoDeAviso aviso;

  public PlanoDeCompromisso(
      Titulo titulo,
      LocalDate dia,
      LocalTime comeca,
      LocalTime termina,
      Recorrencia recorrencia,
      int minutosDePreparo,
      int minutosDeTrajeto,
      int minutosDeAntecedencia,
      ModoDeAviso aviso) {
    exigir(!comeca.equals(termina), "O fim precisa ser diferente do começo");
    exigir(minutosDePreparo >= 0 && minutosDePreparo <= 720, "Use até 12 horas de preparo");
    exigir(minutosDeTrajeto >= 0 && minutosDeTrajeto <= 720, "Use até 12 horas de trajeto");
    exigir(minutosDeAntecedencia >= 0, "A antecedência não pode ser negativa");
    this.titulo = Objects.requireNonNull(titulo);
    this.dia = Objects.requireNonNull(dia);
    this.comeca = comeca;
    this.termina = termina;
    this.recorrencia = Objects.requireNonNull(recorrencia);
    this.minutosDePreparo = minutosDePreparo;
    this.minutosDeTrajeto = minutosDeTrajeto;
    this.minutosDeAntecedencia = minutosDeAntecedencia;
    this.aviso = aviso;
  }

  public Titulo titulo() {
    return titulo;
  }

  public LocalDate dia() {
    return dia;
  }

  public LocalTime comeca() {
    return comeca;
  }

  public LocalTime termina() {
    return termina;
  }

  public Recorrencia recorrencia() {
    return recorrencia;
  }

  public int minutosDePreparo() {
    return minutosDePreparo;
  }

  public int minutosDeTrajeto() {
    return minutosDeTrajeto;
  }

  public int minutosDeAntecedencia() {
    return minutosDeAntecedencia;
  }

  public ModoDeAviso aviso() {
    return aviso;
  }
}

package com.fksoftwares.focaai.domain.alarme;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;

public final class Alarme {
  private final Id id;
  private Titulo titulo;
  private LocalTime hora;
  private Recorrencia recorrencia;
  private LocalDate inicio;
  private boolean ligado;
  private LocalDateTime sonecaAte;

  public Alarme(
      Id id,
      Titulo titulo,
      LocalTime hora,
      Recorrencia recorrencia,
      LocalDate inicio,
      boolean ligado,
      LocalDateTime sonecaAte) {
    this.id = Objects.requireNonNull(id);
    this.titulo = Objects.requireNonNull(titulo);
    this.hora = Objects.requireNonNull(hora);
    this.recorrencia = Objects.requireNonNull(recorrencia);
    this.inicio = Objects.requireNonNull(inicio);
    this.ligado = ligado;
    this.sonecaAte = sonecaAte;
  }

  public static Alarme novo(
      Titulo titulo, LocalTime hora, Recorrencia recorrencia, LocalDateTime agora) {
    return new Alarme(
        Id.novo(), titulo, hora, recorrencia, primeiroDia(hora, agora), true, null);
  }

  private static LocalDate primeiroDia(LocalTime hora, LocalDateTime agora) {
    var hoje = agora.toLocalDate();
    return hoje.atTime(hora).isAfter(agora) ? hoje : hoje.plusDays(1);
  }

  public void revisar(Titulo titulo, LocalTime hora, Recorrencia recorrencia, LocalDateTime agora) {
    this.titulo = titulo;
    this.hora = hora;
    this.recorrencia = recorrencia;
    ligar(agora);
  }

  public void ligar(LocalDateTime agora) {
    inicio = primeiroDia(hora, agora);
    ligado = true;
    sonecaAte = null;
  }

  public void desligar() {
    ligado = false;
    sonecaAte = null;
  }

  public Registro adiar(LocalDateTime agora, int minutos) {
    ligado = true;
    sonecaAte = agora.plusMinutes(minutos).withSecond(0).withNano(0);
    return Registro.de(TipoDeRegistro.ADIAMENTO, titulo.texto(), agora).sobre(id);
  }

  public Registro dispensar(LocalDateTime agora) {
    sonecaAte = null;
    if (!recorrencia.repete()) ligado = false;
    return Registro.de(TipoDeRegistro.ALARME_DISPENSADO, titulo.texto(), agora).sobre(id);
  }

  public Optional<LocalDateTime> proximoToque(LocalDateTime agora) {
    if (!ligado) return Optional.empty();
    if (sonecaAte != null && sonecaAte.isAfter(agora)) return Optional.of(sonecaAte);
    var hoje = agora.toLocalDate();
    var aPartirDe = hoje.atTime(hora).isAfter(agora) ? hoje : hoje.plusDays(1);
    return recorrencia.proxima(inicio, aPartirDe).map(dia -> dia.atTime(hora));
  }

  public Id id() {
    return id;
  }

  public Titulo titulo() {
    return titulo;
  }

  public LocalTime hora() {
    return hora;
  }

  public Recorrencia recorrencia() {
    return recorrencia;
  }

  public LocalDate inicio() {
    return inicio;
  }

  public boolean ligado() {
    return ligado;
  }

  public Optional<LocalDateTime> sonecaAte() {
    return Optional.ofNullable(sonecaAte);
  }
}

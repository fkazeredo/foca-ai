package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.adapter.out.memoria.*;
import com.fksoftwares.focaai.application.port.out.*;
import com.fksoftwares.focaai.configuration.*;
import com.fksoftwares.focaai.domain.aviso.*;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import java.time.*;
import java.util.*;

/** Aplicação inteira em memória, com relógio controlado. */
final class Cenario implements RelogioPort, AgendadorDeAvisosPort, NotificadorPort {
  LocalDateTime agora = LocalDateTime.of(2026, 12, 31, 10, 0);
  final List<Aviso> programados = new ArrayList<>();
  final List<Aviso> sonecas = new ArrayList<>();
  final List<Mensagem> mostrados = new ArrayList<>();
  final CasosDeUso app = new CasosDeUso(PortasEmMemoria.com(this, this, this));

  void avancar(long minutos) {
    agora = agora.plusMinutes(minutos);
  }

  Aviso programado(TipoDeAviso tipo) {
    return programados.stream().filter(aviso -> aviso.tipo() == tipo).findFirst().orElseThrow();
  }

  boolean temProgramado(TipoDeAviso tipo) {
    return programados.stream().anyMatch(aviso -> aviso.tipo() == tipo);
  }

  @Override
  public LocalDateTime agora() {
    return agora;
  }

  @Override
  public Instante instante() {
    long epoch = agora.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    return new Instante(epoch, epoch - 1_000_000);
  }

  @Override
  public void reprogramar(List<Aviso> avisos) {
    programados.clear();
    programados.addAll(avisos);
  }

  @Override
  public void adiar(Aviso aviso) {
    sonecas.add(aviso);
  }

  @Override
  public void mostrar(Aviso aviso, Mensagem mensagem) {
    mostrados.add(mensagem);
  }

  @Override
  public void retirar(Aviso aviso) {}

  @Override
  public void acompanhar(Optional<SessaoDeFoco> sessao) {}
}

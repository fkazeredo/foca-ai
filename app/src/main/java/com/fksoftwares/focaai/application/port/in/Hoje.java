package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

/** Resposta para "o que eu faço agora, o que vem depois e quanto tempo eu tenho?". */
public final class Hoje {
  private final LocalDateTime agora;
  private final Dia dia;
  private final Optional<ItemDoDia> proximaAcao;
  private final Optional<SessaoDeFoco> sessao;
  private final boolean naRua;
  private final boolean essencial;
  private final List<Tarefa> semData;
  private final List<Tarefa> deAntes;
  private final List<Desejo> paraRever;

  public Hoje(
      LocalDateTime agora,
      Dia dia,
      Optional<ItemDoDia> proximaAcao,
      Optional<SessaoDeFoco> sessao,
      boolean naRua,
      boolean essencial,
      List<Tarefa> semData,
      List<Tarefa> deAntes,
      List<Desejo> paraRever) {
    this.agora = agora;
    this.dia = dia;
    this.proximaAcao = proximaAcao;
    this.sessao = sessao;
    this.naRua = naRua;
    this.essencial = essencial;
    this.semData = semData;
    this.deAntes = deAntes;
    this.paraRever = paraRever;
  }

  public LocalDateTime agora() {
    return agora;
  }

  public Dia dia() {
    return dia;
  }

  public Optional<ItemDoDia> proximaAcao() {
    return proximaAcao;
  }

  public OptionalLong minutosLivres() {
    return dia.minutosLivres(agora);
  }

  public Optional<SessaoDeFoco> sessao() {
    return sessao;
  }

  public boolean naRua() {
    return naRua;
  }

  public boolean essencial() {
    return essencial;
  }

  public List<Tarefa> semData() {
    return semData;
  }

  /** Tarefas de dias anteriores que ficaram abertas. */
  public List<Tarefa> deAntes() {
    return deAntes;
  }

  public List<Desejo> paraRever() {
    return paraRever;
  }
}

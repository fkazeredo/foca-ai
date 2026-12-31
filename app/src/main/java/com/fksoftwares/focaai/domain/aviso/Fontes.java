package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.util.List;
import java.util.Optional;

/** Tudo que pode gerar aviso, reunido para a programação. */
public final class Fontes {
  List<Tarefa> tarefas = List.of();
  List<Rotina> rotinas = List.of();
  List<Compromisso> compromissos = List.of();
  List<Alarme> alarmes = List.of();
  List<Desejo> desejos = List.of();
  Optional<SessaoDeFoco> sessao = Optional.empty();
  Optional<Saida> saida = Optional.empty();
  boolean dicas;

  private Fontes() {}

  public static Fontes vazias() {
    return new Fontes();
  }

  private Fontes copia() {
    var nova = new Fontes();
    nova.tarefas = tarefas;
    nova.rotinas = rotinas;
    nova.compromissos = compromissos;
    nova.alarmes = alarmes;
    nova.desejos = desejos;
    nova.sessao = sessao;
    nova.saida = saida;
    nova.dicas = dicas;
    return nova;
  }

  public Fontes comTarefas(List<Tarefa> lista) {
    var nova = copia();
    nova.tarefas = List.copyOf(lista);
    return nova;
  }

  public Fontes comRotinas(List<Rotina> lista) {
    var nova = copia();
    nova.rotinas = List.copyOf(lista);
    return nova;
  }

  public Fontes comCompromissos(List<Compromisso> lista) {
    var nova = copia();
    nova.compromissos = List.copyOf(lista);
    return nova;
  }

  public Fontes comAlarmes(List<Alarme> lista) {
    var nova = copia();
    nova.alarmes = List.copyOf(lista);
    return nova;
  }

  public Fontes comDesejos(List<Desejo> lista) {
    var nova = copia();
    nova.desejos = List.copyOf(lista);
    return nova;
  }

  public Fontes comSessao(SessaoDeFoco aberta) {
    var nova = copia();
    nova.sessao = Optional.ofNullable(aberta);
    return nova;
  }

  public Fontes comSaida(Saida aberta) {
    var nova = copia();
    nova.saida = Optional.ofNullable(aberta);
    return nova;
  }

  public Fontes comDicas(boolean ligadas) {
    var nova = copia();
    nova.dicas = ligadas;
    return nova;
  }
}

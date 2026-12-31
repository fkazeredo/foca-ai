package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.saida.Lembrete;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Calcula os próximos avisos. O passado nunca entra, então voltar depois de dias não cobra nada. */
public final class ProgramacaoDeAvisosService {
  private static final int DIAS_A_FRENTE = 65;
  private static final int[] HORAS_DAS_DICAS = {9, 14, 19};
  private static final int MINUTOS_DA_ULTIMA_ETAPA = 5;

  public List<Aviso> programar(Fontes fontes, LocalDateTime agora) {
    var avisos = new ArrayList<Aviso>();
    fontes.tarefas.forEach(tarefa -> daTarefa(tarefa, avisos));
    fontes.rotinas.forEach(rotina -> daRotina(rotina, agora, avisos));
    fontes.compromissos.forEach(compromisso -> doCompromisso(compromisso, agora, avisos));
    fontes.alarmes.forEach(
        alarme ->
            alarme
                .proximoToque(agora)
                .ifPresent(
                    quando ->
                        avisos.add(
                            new Aviso(
                                TipoDeAviso.ALARME,
                                alarme.id(),
                                alarme.titulo().texto(),
                                quando,
                                Intensidade.ALARME))));
    fontes.desejos.stream()
        .filter(desejo -> desejo.esperando())
        .forEach(
            desejo ->
                avisos.add(
                    new Aviso(
                        TipoDeAviso.DESEJO,
                        desejo.id(),
                        desejo.nome().texto(),
                        desejo.reverEm(),
                        Intensidade.LEMBRETE)));
    fontes.sessao.ifPresent(sessao -> daSessao(sessao, avisos));
    fontes.saida.ifPresent(saida -> daSaida(saida, agora, avisos));
    if (fontes.dicas && fontes.sessao.isEmpty() && fontes.saida.isEmpty()) dicas(agora, avisos);
    return avisos.stream()
        .filter(aviso -> aviso.quando().isAfter(agora))
        .sorted(Comparator.comparing(Aviso::quando))
        .collect(Collectors.toList());
  }

  private void daTarefa(Tarefa tarefa, List<Aviso> avisos) {
    var plano = tarefa.plano();
    if (!tarefa.aberta() || !plano.aviso().avisa()) return;
    var quando = plano.dia().orElseThrow().atTime(plano.hora().orElseThrow());
    avisos.add(
        new Aviso(
            TipoDeAviso.TAREFA, tarefa.id(), tarefa.titulo(), quando, intensidade(plano.aviso())));
  }

  private void daRotina(Rotina rotina, LocalDateTime agora, List<Aviso> avisos) {
    if (!rotina.plano().aviso().avisa()) return;
    for (var dia = agora.toLocalDate();
        dia.isBefore(agora.toLocalDate().plusDays(DIAS_A_FRENTE));
        dia = dia.plusDays(1)) {
      var hora = rotina.horario(dia);
      if (hora.isEmpty() || !rotina.pendente(dia) || !dia.atTime(hora.get()).isAfter(agora))
        continue;
      avisos.add(
          new Aviso(
              TipoDeAviso.ROTINA,
              rotina.id(),
              rotina.titulo(),
              dia.atTime(hora.get()),
              intensidade(rotina.plano().aviso())));
      return;
    }
  }

  private void doCompromisso(Compromisso compromisso, LocalDateTime agora, List<Aviso> avisos) {
    var plano = compromisso.plano();
    if (!plano.aviso().avisa()) return;
    for (var dia = agora.toLocalDate();
        dia.isBefore(agora.toLocalDate().plusDays(DIAS_A_FRENTE));
        dia = dia.plusDays(1)) {
      if (!compromisso.ocorre(dia) || !compromisso.comecaEm(dia).isAfter(agora)) continue;
      var modo = intensidade(plano.aviso());
      if (plano.minutosDePreparo() > 0)
        avisos.add(aviso(TipoDeAviso.PREPARAR, compromisso, compromisso.preparaEm(dia), modo));
      if (plano.minutosDeTrajeto() > 0)
        avisos.add(aviso(TipoDeAviso.SAIR, compromisso, compromisso.saiEm(dia), modo));
      var lembrar = compromisso.comecaEm(dia).minusMinutes(plano.minutosDeAntecedencia());
      avisos.add(aviso(TipoDeAviso.COMPROMISSO, compromisso, lembrar, modo));
      return;
    }
  }

  private Aviso aviso(
      TipoDeAviso tipo, Compromisso compromisso, LocalDateTime quando, Intensidade modo) {
    return new Aviso(tipo, compromisso.id(), compromisso.titulo(), quando, modo);
  }

  private void daSessao(SessaoDeFoco sessao, List<Aviso> avisos) {
    if (sessao.terminaEm().isEmpty()) return;
    var fim = sessao.terminaEm().get();
    var tipo = sessao.descanso() ? TipoDeAviso.FIM_DO_DESCANSO : TipoDeAviso.FIM_DO_FOCO;
    avisos.add(new Aviso(tipo, null, sessao.titulo(), fim, Intensidade.ALARME));
    if (!sessao.descanso() && sessao.cronometro().duracao() > 2 * MINUTOS_DA_ULTIMA_ETAPA * 60)
      avisos.add(
          new Aviso(
              TipoDeAviso.ULTIMA_ETAPA,
              null,
              sessao.titulo(),
              fim.minusMinutes(MINUTOS_DA_ULTIMA_ETAPA),
              Intensidade.DISCRETO));
  }

  private void daSaida(Saida saida, LocalDateTime agora, List<Aviso> avisos) {
    for (var lembrete : saida.lembretes(agora)) {
      var tipo =
          lembrete.motivo() == Lembrete.Motivo.CONFERIR_PLANO
              ? TipoDeAviso.RUA_PLANO
              : TipoDeAviso.RUA_VOLTA;
      avisos.add(new Aviso(tipo, null, "", lembrete.quando(), Intensidade.DISCRETO));
    }
  }

  private void dicas(LocalDateTime agora, List<Aviso> avisos) {
    for (int hora : HORAS_DAS_DICAS) {
      var quando = agora.toLocalDate().atTime(hora, 0);
      avisos.add(
          new Aviso(
              TipoDeAviso.DICA,
              null,
              "",
              quando.isAfter(agora) ? quando : quando.plusDays(1),
              Intensidade.DISCRETO));
    }
  }

  private Intensidade intensidade(ModoDeAviso modo) {
    return modo == ModoDeAviso.ALARME ? Intensidade.ALARME : Intensidade.LEMBRETE;
  }
}

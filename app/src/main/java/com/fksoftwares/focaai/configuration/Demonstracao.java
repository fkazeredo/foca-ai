package com.fksoftwares.focaai.configuration;

import android.os.SystemClock;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.agenda.PlanoDeCompromisso;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

/** O aplicativo de verdade, com dados de exemplo e sem tocar em nada da pessoa. */
public final class Demonstracao {
  private static final LocalTime HORA_DE_EXEMPLO = LocalTime.of(12, 40);

  private Demonstracao() {}

  public static CasosDeUso montar(LocalDate hoje) {
    var relogio = new RelogioDeExemplo(hoje.atTime(HORA_DE_EXEMPLO));
    var portas = PortasEmMemoria.silenciosas(relogio);
    var casos = new CasosDeUso(portas);
    casos.tarefas.salvar(
        null,
        new PlanoDeTarefa(
            new Titulo("Revisar proposta"),
            hoje,
            null,
            30,
            Prioridade.ESSENCIAL,
            List.of("Abrir o arquivo", "Conferir a seção 3"),
            ModoDeAviso.SILENCIO));
    casos.agenda.salvar(null, compromisso("Reunião", hoje, 14, 0, 15, 0, 0));
    casos.agenda.salvar(null, compromisso("Ensaio", hoje, 19, 30, 22, 0, 40));
    int[] minutosPorDia = {95, 40, 70, 55, 25, 50};
    for (int i = 0; i < minutosPorDia.length; i++)
      portas.historico.registrar(
          Registro.de(
                  TipoDeRegistro.FOCO, "Revisar proposta", hoje.minusDays(i + 1L).atTime(10, 5))
              .durando(minutosPorDia[i] * 60L));
    portas.historico.registrar(
        Registro.de(TipoDeRegistro.TAREFA_CONCLUIDA, "Enviar orçamento", hoje.atTime(11, 20)));
    return casos;
  }

  private static PlanoDeCompromisso compromisso(
      String titulo, LocalDate dia, int h, int m, int hFim, int mFim, int trajeto) {
    return new PlanoDeCompromisso(
        new Titulo(titulo),
        dia,
        LocalTime.of(h, m),
        LocalTime.of(hFim, mFim),
        Recorrencia.nenhuma(),
        0,
        trajeto,
        0,
        ModoDeAviso.SILENCIO);
  }

  private static final class RelogioDeExemplo implements RelogioPort {
    private final LocalDateTime inicio;
    private final long partida = SystemClock.elapsedRealtime();

    RelogioDeExemplo(LocalDateTime inicio) {
      this.inicio = inicio;
    }

    @Override
    public LocalDateTime agora() {
      return inicio.plus(Duration.ofMillis(SystemClock.elapsedRealtime() - partida));
    }

    @Override
    public Instante instante() {
      return new Instante(
          agora().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
          SystemClock.elapsedRealtime());
    }
  }
}

package com.fksoftwares.focaai.configuration;

import android.os.SystemClock;
import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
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
    casos.itens.salvar(
        null,
        plano(TipoDeItem.TAREFA, "Revisar proposta")
            .quando(Quando.noDia(hoje))
            .com(Detalhes.nenhum().durando(30).com(Prioridade.ALTA))
            .comEtapas(List.of("Abrir o arquivo", "Conferir a seção 3")));
    casos.itens.salvar(
        null,
        plano(TipoDeItem.COMPROMISSO, "Reunião")
            .quando(Quando.em(hoje, LocalTime.of(14, 0)))
            .com(Detalhes.nenhum().durando(60)));
    casos.itens.salvar(
        null,
        plano(TipoDeItem.COMPROMISSO, "Ensaio")
            .quando(Quando.em(hoje, LocalTime.of(19, 30)))
            .com(Detalhes.nenhum().durando(150).saindo(0, 40)));
    casos.rotinas.salvar(
        null,
        new Titulo("Trabalho"),
        Recorrencia.diaria(),
        List.of(
            new ItemDaRotina(
                null,
                plano(TipoDeItem.MARCO, "Fim do expediente")
                    .quando(Quando.em(hoje, LocalTime.of(18, 0))))));
    int[] minutosPorDia = {95, 40, 70, 55, 25, 50};
    for (int i = 0; i < minutosPorDia.length; i++)
      portas.historico.registrar(
          Registro.de(
                  TipoDeRegistro.FOCO, "Revisar proposta", hoje.minusDays(i + 1L).atTime(10, 5))
              .durando(minutosPorDia[i] * 60L));
    portas.historico.registrar(
        Registro.de(TipoDeRegistro.FEITO, "Enviar orçamento", hoje.atTime(11, 20)));
    return casos;
  }

  private static PlanoDeItem plano(TipoDeItem tipo, String titulo) {
    return PlanoDeItem.de(tipo, new Titulo(titulo)).avisando(ModoDeAviso.SILENCIO);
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

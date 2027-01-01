package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Before;
import org.junit.Test;

public class MarcarFeriadoTest {
  private static final LocalDate SEXTA = LocalDate.of(2027, 1, 1);

  private final Cenario cenario = new Cenario();
  private Id trabalho;
  private Id folga;

  private PlanoDeItem plano(TipoDeItem tipo, String titulo, int hora) {
    return PlanoDeItem.de(tipo, new Titulo(titulo))
        .quando(Quando.em(SEXTA, LocalTime.of(hora, 0)));
  }

  private Id rotina(String nome, Recorrencia dias, PlanoDeItem... planos) {
    return cenario.app.rotinas.salvar(
        null,
        new Titulo(nome),
        dias,
        List.of(planos).stream()
            .map(plano -> new ItemDaRotina(null, plano))
            .collect(Collectors.toList()));
  }

  @Before
  public void montar() {
    trabalho =
        rotina(
            "Trabalho",
            Recorrencia.diasUteis(),
            plano(TipoDeItem.COMPROMISSO, "Reunião", 10),
            plano(TipoDeItem.REMEDIO, "Vitamina", 11));
    folga =
        rotina(
            "Fim de semana",
            Recorrencia.nosDias(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)),
            plano(TipoDeItem.LEMBRETE, "Regar as plantas", 15));
    cenario.app.itens.salvar(null, plano(TipoDeItem.COMPROMISSO, "Dentista", 16));
  }

  private Dia dia(LocalDate data) {
    return cenario.app.agenda.consultar(Periodo.dia(data)).get(0);
  }

  private List<String> titulos(LocalDate data) {
    return dia(data).itens().stream().map(ItemDoDia::titulo).collect(Collectors.toList());
  }

  @Test
  public void soMarcarNaoMudaNadaNoDia() {
    cenario.app.feriados.marcar(SEXTA, Optional.empty());
    assertTrue(dia(SEXTA).feriado());
    assertEquals(List.of("Reunião", "Vitamina", "Dentista"), titulos(SEXTA));
  }

  @Test
  public void feriadoComoSabadoTrocaAsRotinasEMantemOCompromissoAvulso() {
    var antes = cenario.app.feriados.consultar(SEXTA);
    var comoSabado = antes.comoEm(DayOfWeek.SATURDAY);
    assertEquals(Set.of(folga), comoSabado);
    assertEquals(List.of("Vitamina"), antes.remediosSemAviso(comoSabado));
    assertEquals("Dentista", antes.foraDasRotinas().get(0).titulo());
    cenario.app.feriados.marcar(SEXTA, Optional.of(comoSabado));
    assertEquals(List.of("Regar as plantas", "Dentista"), titulos(SEXTA));
    assertEquals(List.of("Reunião", "Vitamina"), titulos(SEXTA.plusDays(3)));
    assertFalse(antes.mudou());
    assertTrue(cenario.app.feriados.consultar(SEXTA).mudou());
    assertTrue(
        cenario.programados.stream()
            .noneMatch(
                aviso ->
                    aviso.titulo().equals("Reunião")
                        && aviso.quando().toLocalDate().equals(SEXTA)));
  }

  @Test
  public void desmarcarDevolveODia() {
    cenario.app.feriados.marcar(SEXTA, Optional.of(Set.of(folga)));
    cenario.app.feriados.desmarcar(SEXTA);
    assertFalse(dia(SEXTA).feriado());
    assertEquals(List.of("Reunião", "Vitamina", "Dentista"), titulos(SEXTA));
    assertEquals(Set.of(trabalho), cenario.app.feriados.consultar(SEXTA).ligadas());
  }
}

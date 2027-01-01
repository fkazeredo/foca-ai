package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.EscolhasDoDia;
import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Before;
import org.junit.Test;

public class PersonalizarDiaTest {
  private static final LocalDate SEXTA = LocalDate.of(2027, 1, 1);

  private static final Feriado ANO_NOVO = Feriado.chamado(SEXTA, "Ano Novo");

  private final Cenario cenario = new Cenario();
  private Id trabalho;
  private Id fimDeSemana;
  private Id viagem;
  private Id dentista;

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
    cenario.agora = SEXTA.atTime(8, 0);
    trabalho =
        rotina(
            "Trabalho",
            Recorrencia.diasUteis(),
            plano(TipoDeItem.COMPROMISSO, "Reunião", 10),
            plano(TipoDeItem.REMEDIO, "Vitamina", 11));
    fimDeSemana =
        rotina(
            "Fim de semana",
            Recorrencia.nosDias(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)),
            plano(TipoDeItem.LEMBRETE, "Regar as plantas", 15));
    viagem =
        rotina("Viagem", Recorrencia.nenhuma(), plano(TipoDeItem.LEMBRETE, "Fazer a mala", 8));
    dentista = cenario.app.itens.salvar(null, plano(TipoDeItem.COMPROMISSO, "Dentista", 16));
  }

  private Dia dia(LocalDate data) {
    return cenario.app.agenda.consultar(Periodo.dia(data)).get(0);
  }

  private List<String> titulos(LocalDate data) {
    return dia(data).itens().stream().map(ItemDoDia::titulo).collect(Collectors.toList());
  }

  private Id idDe(String titulo) {
    return cenario.app.itens.listar().stream()
        .filter(item -> item.titulo().equals(titulo))
        .findFirst()
        .orElseThrow()
        .id();
  }

  private EscolhasDoDia escolhas(Set<Id> rotinas, Set<Id> fora) {
    return new EscolhasDoDia(null, rotinas, fora, Map.of(), Map.of());
  }

  @Test
  public void soMarcarFeriadoNaoMudaNadaNoDia() {
    cenario.app.dia.marcarFeriado(ANO_NOVO);
    assertEquals(Optional.of(ANO_NOVO), dia(SEXTA).feriado());
    assertEquals(Optional.of(ANO_NOVO), cenario.app.hoje.consultar().dia().feriado());
    assertEquals(List.of("Reunião", "Vitamina", "Dentista"), titulos(SEXTA));
  }

  @Test
  public void feriadoComoSabadoTrocaAsRotinasEMantemOCompromissoAvulso() {
    var antes = cenario.app.dia.consultar(SEXTA);
    var comoSabado = escolhas(antes.comoEm(DayOfWeek.SATURDAY), Set.of()).com(ANO_NOVO);
    assertEquals(Set.of(fimDeSemana), comoSabado.rotinas());
    assertEquals(List.of("Vitamina"), antes.remediosSemAviso(comoSabado));
    cenario.app.dia.salvar(SEXTA, comoSabado);
    assertTrue(dia(SEXTA).feriado().isPresent());
    assertEquals(List.of("Regar as plantas", "Dentista"), titulos(SEXTA));
    assertEquals(List.of("Reunião", "Vitamina"), titulos(SEXTA.plusDays(3)));
    assertTrue(
        cenario.programados.stream()
            .noneMatch(
                aviso ->
                    aviso.titulo().equals("Reunião")
                        && aviso.quando().toLocalDate().equals(SEXTA)));
    cenario.app.dia.desmarcarFeriado(SEXTA);
    assertTrue(dia(SEXTA).feriado().isEmpty());
    assertEquals(List.of("Reunião", "Vitamina", "Dentista"), titulos(SEXTA));
  }

  @Test
  public void oHistoricoGuardaONomeDoFeriado() {
    cenario.app.dia.marcarFeriado(ANO_NOVO);
    cenario.app.dia.marcarFeriado(Feriado.chamado(LocalDate.of(2027, 4, 21), "Tiradentes"));
    var ano = cenario.app.historico.consultar(Periodo.ano(SEXTA));
    assertEquals(List.of(ANO_NOVO), ano.feriados());
    assertTrue(
        ano.todos().stream().anyMatch(registro -> registro.titulo().equals("Tiradentes")));
    assertThrows(RegraVioladaException.class, () -> Feriado.chamado(SEXTA, " "));
  }

  @Test
  public void desfazerDevolveONomeAnterior() {
    cenario.app.dia.marcarFeriado(ANO_NOVO);
    var antes =
        cenario.app.dia.salvar(
            SEXTA,
            escolhas(Set.of(trabalho), Set.of()).com(Feriado.chamado(SEXTA, "Folga")));
    assertEquals("Folga", dia(SEXTA).feriado().orElseThrow().nome());
    cenario.app.dia.salvar(SEXTA, antes);
    assertEquals(Optional.of(ANO_NOVO), dia(SEXTA).feriado());
  }

  @Test
  public void aRotinaSemDiaValeSoNaDataEscolhida() {
    cenario.app.dia.salvar(SEXTA, escolhas(Set.of(viagem), Set.of()));
    assertEquals(List.of("Fazer a mala", "Dentista"), titulos(SEXTA));
    assertFalse(titulos(SEXTA.plusDays(1)).contains("Fazer a mala"));
  }

  @Test
  public void tirarUmItemValeSoNaqueleDiaEDaParaDesfazer() {
    var vitamina = idDe("Vitamina");
    var antes = cenario.app.dia.salvar(SEXTA, escolhas(Set.of(trabalho), Set.of(vitamina)));
    assertEquals(List.of("Reunião", "Dentista"), titulos(SEXTA));
    assertTrue(titulos(SEXTA.plusDays(3)).contains("Vitamina"));
    assertTrue(cenario.app.dia.consultar(SEXTA).mudou());
    cenario.app.dia.salvar(SEXTA, antes);
    assertEquals(List.of("Reunião", "Vitamina", "Dentista"), titulos(SEXTA));
    assertFalse(cenario.app.dia.consultar(SEXTA).mudou());
  }

  @Test
  public void aHoraMudaSoNaqueleDia() {
    var reuniao = idDe("Reunião");
    cenario.app.dia.salvar(
        SEXTA,
        new EscolhasDoDia(
            null,
            Set.of(trabalho),
            Set.of(),
            Map.of(reuniao, SEXTA.atTime(17, 0)),
            Map.of()));
    assertEquals(List.of("Vitamina", "Dentista", "Reunião"), titulos(SEXTA));
    assertEquals("Reunião", titulos(SEXTA.plusDays(3)).get(0));
  }

  @Test
  public void oAvulsoVaiParaOutroDiaEVoltaAoDesfazer() {
    var antes =
        cenario.app.dia.salvar(
            SEXTA,
            new EscolhasDoDia(
                null,
                Set.of(trabalho),
                Set.of(),
                Map.of(),
                Map.of(dentista, SEXTA.plusDays(3))));
    assertFalse(titulos(SEXTA).contains("Dentista"));
    assertTrue(titulos(SEXTA.plusDays(3)).contains("Dentista"));
    cenario.app.dia.salvar(SEXTA, antes);
    assertTrue(titulos(SEXTA).contains("Dentista"));
  }
}

package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class GerenciarRotinasTest {
  private final Cenario cenario = new Cenario();

  private PlanoDeItem dormir(int hora) {
    return PlanoDeItem.de(TipoDeItem.SONO, new Titulo("Dormir"))
        .quando(Quando.em(cenario.agora.toLocalDate(), LocalTime.of(hora, 0)));
  }

  private List<Item> itensDa(Id rotina) {
    return cenario.app.itens.listar().stream()
        .filter(item -> item.plano().rotina().equals(Optional.of(rotina)))
        .collect(Collectors.toList());
  }

  private LocalTime horaDe(Id rotina) {
    var itens = itensDa(rotina);
    assertEquals(1, itens.size());
    return itens.get(0).plano().quando().hora().orElseThrow();
  }

  private ItemDaRotina novo(TipoDeItem tipo, String titulo, int hora) {
    return new ItemDaRotina(
        null,
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(
                Quando.em(cenario.agora.toLocalDate(), LocalTime.of(hora, 0))
                    .deMadrugada(hora < 4)));
  }

  private String noCartao() {
    return cenario.app.hoje.consultar().proximaAcao().orElseThrow().item().titulo();
  }

  private List<String> hoje() {
    return cenario.app.hoje.consultar().daquiParaFrente().stream()
        .map(ItemDoDia::titulo)
        .collect(Collectors.toList());
  }

  private List<String> amanha() {
    return cenario.app.hoje.consultar().amanha().stream()
        .map(ItemDoDia::titulo)
        .collect(Collectors.toList());
  }

  @Test
  public void criadaDeMadrugadaARotinaComecaPeloAcordarENaoPeloDormir() {
    cenario.agora = LocalDateTime.of(2027, 1, 1, 1, 47);
    cenario.app.rotinas.salvar(
        null,
        new Titulo("Folga"),
        Recorrencia.diaria(),
        List.of(novo(TipoDeItem.SONO, "Dormir", 3), novo(TipoDeItem.ACORDAR, "Acordar", 8)));
    assertEquals(List.of("Acordar", "Dormir"), hoje());
    assertEquals(List.of("Acordar", "Dormir"), amanha());
  }

  @Test
  public void deMadrugadaOQueAindaVemNestaNoiteNaoEsperaUmDia() {
    cenario.agora = LocalDateTime.of(2027, 1, 1, 1, 47);
    cenario.app.rotinas.salvar(
        null,
        new Titulo("Cuidados"),
        Recorrencia.diaria(),
        List.of(
            novo(TipoDeItem.REMEDIO, "Vitamina", 2), novo(TipoDeItem.ACORDAR, "Acordar", 8)));
    assertEquals("Vitamina", noCartao());
    assertEquals(List.of("Acordar", "Vitamina"), hoje());
  }

  @Test
  public void depoisDaMeiaNoiteHojeMostraOFimDaNoiteEODiaNovo() {
    cenario.app.rotinas.salvar(
        null,
        new Titulo("Folga"),
        Recorrencia.diaria(),
        List.of(
            novo(TipoDeItem.ACORDAR, "Acordar", 8),
            novo(TipoDeItem.LEMBRETE, "Regar as plantas", 22),
            novo(TipoDeItem.SONO, "Dormir", 3)));
    cenario.agora = LocalDateTime.of(2027, 1, 1, 1, 52);
    var agora = cenario.app.hoje.consultar();
    assertEquals(cenario.agora.toLocalDate(), agora.dia().data());
    assertEquals("Dormir", noCartao());
    assertEquals(List.of("Acordar", "Regar as plantas", "Dormir"), hoje());
    assertEquals("Regar as plantas", agora.faltaConfirmar().get(0).titulo());
    cenario.agora = LocalDateTime.of(2027, 1, 1, 10, 0);
    assertTrue(cenario.app.hoje.consultar().faltaConfirmar().isEmpty());
  }

  private boolean naAgenda(LocalDate dia, String titulo) {
    return cenario.app.agenda.consultar(Periodo.dia(dia)).get(0).itens().stream()
        .anyMatch(item -> item.titulo().equals(titulo));
  }

  @Test
  public void segundaASextaCriadaEEditadaNaMadrugadaDeSextaNaoValeParaQuinta() {
    var quinta = LocalDate.of(2026, 12, 31);
    cenario.agora = quinta.plusDays(1).atTime(1, 47);
    var daily = novo(TipoDeItem.COMPROMISSO, "Reunião da equipe", 10);
    var id =
        cenario.app.rotinas.salvar(
            null, new Titulo("Trabalho"), Recorrencia.diasUteis(), List.of(daily));
    cenario.app.rotinas.salvar(
        id,
        new Titulo("Trabalho"),
        Recorrencia.diasUteis(),
        List.of(new ItemDaRotina(itensDa(id).get(0).id(), daily.plano())));
    assertFalse(naAgenda(quinta, "Reunião da equipe"));
    assertTrue(naAgenda(quinta.plusDays(1), "Reunião da equipe"));
    assertFalse(naAgenda(quinta.plusDays(2), "Reunião da equipe"));
    assertEquals(List.of("Reunião da equipe"), hoje());
  }

  @Test
  public void oQueSeRepeteNaoNasceNoPassado() {
    cenario.agora = LocalDateTime.of(2027, 1, 1, 15, 0);
    var plano =
        novo(TipoDeItem.COMPROMISSO, "Reunião da equipe", 10).plano();
    cenario.app.itens.salvar(
        null, plano.quando(plano.quando().repetindo(Recorrencia.diasUteis())));
    assertFalse(naAgenda(LocalDate.of(2027, 1, 1), "Reunião da equipe"));
    assertTrue(naAgenda(LocalDate.of(2027, 1, 4), "Reunião da equipe"));
  }

  @Test
  public void criadaDeTardeAindaValeParaEstaNoite() {
    cenario.agora = LocalDateTime.of(2027, 1, 1, 15, 0);
    cenario.app.rotinas.salvar(
        null,
        new Titulo("Folga"),
        Recorrencia.diaria(),
        List.of(novo(TipoDeItem.SONO, "Dormir", 3), novo(TipoDeItem.ACORDAR, "Acordar", 8)));
    assertEquals(List.of("Dormir"), hoje());
    assertEquals(List.of("Acordar", "Dormir"), amanha());
  }

  @Test
  public void mudarOuExcluirADuplicataNaoMexeNaOriginal() {
    var rotinas = cenario.app.rotinas;
    var semana =
        rotinas.salvar(
            null,
            new Titulo("Semana"),
            Recorrencia.diasUteis(),
            List.of(new ItemDaRotina(null, dormir(22))));
    var plano = itensDa(semana).get(0).plano();
    var sexta =
        rotinas.salvar(
            null,
            new Titulo("Sexta"),
            Recorrencia.nosDias(Set.of(DayOfWeek.FRIDAY)),
            List.of(new ItemDaRotina(null, plano)));
    rotinas.salvar(
        sexta,
        new Titulo("Sexta"),
        Recorrencia.nosDias(Set.of(DayOfWeek.FRIDAY)),
        List.of(new ItemDaRotina(itensDa(sexta).get(0).id(), dormir(23))));
    assertEquals(LocalTime.of(22, 0), horaDe(semana));
    assertEquals(LocalTime.of(23, 0), horaDe(sexta));
    rotinas.excluir(sexta);
    assertEquals(LocalTime.of(22, 0), horaDe(semana));
    assertTrue(itensDa(sexta).isEmpty());
  }
}

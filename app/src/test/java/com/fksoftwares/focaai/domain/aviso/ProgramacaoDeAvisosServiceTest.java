package com.fksoftwares.focaai.domain.aviso;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.foco.*;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.Test;

public class ProgramacaoDeAvisosServiceTest {
  private static final LocalDate HOJE = LocalDate.of(2027, 1, 4);
  private static final LocalDateTime AGORA = HOJE.atTime(8, 0);
  private static final Rotinas NENHUMA = new Rotinas(List.of());
  private final ProgramacaoDeAvisosService programacao = new ProgramacaoDeAvisosService();

  private PlanoDeItem plano(TipoDeItem tipo, String titulo, int hora, int minuto) {
    return PlanoDeItem.de(tipo, new Titulo(titulo))
        .quando(Quando.em(HOJE, LocalTime.of(hora, minuto)))
        .com(Detalhes.nenhum().durando(tipo.temHoraDeParar() ? 60 : 0));
  }

  @Test
  public void comAntecedenciaDeDiasNenhumAvisoFicaParaTras() {
    var diario =
        Item.novo(
            plano(TipoDeItem.LEMBRETE, "A", 9, 0)
                .quando(
                    Quando.em(HOJE, LocalTime.of(9, 0)).repetindo(Recorrencia.diaria()))
                .avisando(Antecedencia.emDias(5, 0)));
    var proximo = programar(NENHUMA, diario).get(0);
    assertEquals(AGORA.withHour(9), proximo.quando());
    assertTrue(
        programar(NENHUMA, diario).stream()
            .anyMatch(
                aviso ->
                    aviso.passo().equals(Optional.of(Passo.NOTIFICACAO_ANTES))
                        && aviso.quando().equals(AGORA.withHour(9))));
    var aniversario =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.DATA_ESPECIAL, new Titulo("B"))
                .quando(
                    Quando.em(HOJE.minusDays(265), LocalTime.of(9, 0))
                        .repetindo(Recorrencia.anual()))
                .avisando(Antecedencia.emDias(100, 0)));
    assertEquals(AGORA.withHour(9), programar(NENHUMA, aniversario).get(0).quando());
  }

  @Test
  public void oDeslocamentoDeHorasChamaParaSairNoDiaAnterior() {
    var viagem =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.COMPROMISSO, new Titulo("Viagem"))
                .quando(Quando.em(HOJE.plusDays(1), LocalTime.of(6, 0)))
                .com(Detalhes.nenhum().saindo(120, 10 * 60))
                .avisando(Antecedencia.de(60, 0)));
    var horas =
        programar(NENHUMA, viagem).stream().limit(3).map(Aviso::quando).collect(Collectors.toList());
    assertEquals(
        List.of(HOJE.atTime(18, 0), HOJE.atTime(19, 0), HOJE.atTime(20, 0)), horas);
  }

  private List<Aviso> programar(Rotinas rotinas, Item... itens) {
    return programacao.programar(Fontes.de(List.of(itens), rotinas), AGORA);
  }

  @Test
  public void aHoraTocaEAsPerguntasVaoFicandoDiscretas() {
    var avisos = programar(NENHUMA, Item.novo(plano(TipoDeItem.LEMBRETE, "A", 9, 0)));
    assertEquals(
        List.of(
            Intensidade.LEMBRETE,
            Intensidade.ALARME,
            Intensidade.ALARME,
            Intensidade.LEMBRETE,
            Intensidade.POP_UP,
            Intensidade.DISCRETO,
            Intensidade.LEMBRETE),
        avisos.stream().map(Aviso::intensidade).toList());
    assertEquals(HOJE.atTime(9, 0), avisos.get(2).quando());
  }

  @Test
  public void oQuePrecisaSerLembradoTocaAlarmeEODesejoNao() {
    for (var tipo : TipoDeItem.values()) {
      if (tipo.ficaGuardado() || tipo == TipoDeItem.HABITO) continue;
      boolean toca =
          programar(NENHUMA, Item.novo(plano(tipo, "A", 9, 0))).stream()
              .anyMatch(aviso -> aviso.intensidade() == Intensidade.ALARME);
      assertEquals(tipo.name(), tipo != TipoDeItem.DESEJO, toca);
    }
  }

  @Test
  public void oPassadoNuncaCobra() {
    var deOntem =
        plano(TipoDeItem.LEMBRETE, "A", 7, 0)
            .quando(Quando.em(HOJE.minusDays(1), LocalTime.of(7, 0)));
    assertTrue(programar(NENHUMA, Item.novo(deOntem)).isEmpty());
    var deHoje = programar(NENHUMA, Item.novo(plano(TipoDeItem.LEMBRETE, "A", 7, 0)));
    assertEquals(1, deHoje.size());
    assertEquals(Optional.of(Passo.ULTIMA_CHANCE), deHoje.get(0).passo());
  }

  @Test
  public void aRotinaProgramaHojeEAProximaVez() {
    var diaria = Rotina.nova(new Titulo("Cuidados"), Recorrencia.diaria(), HOJE);
    var avisos =
        programar(
            new Rotinas(List.of(diaria)),
            Item.novo(plano(TipoDeItem.REMEDIO, "Vitamina", 21, 0).naRotina(diaria.id())));
    assertEquals(HOJE.atTime(20, 50), avisos.get(0).quando());
    assertTrue(avisos.stream().anyMatch(a -> a.quando().equals(HOJE.plusDays(1).atTime(21, 0))));
  }

  @Test
  public void duranteOCompromissoAHoraTocaEAsPerguntasEsperam() {
    var reuniao = Item.novo(plano(TipoDeItem.COMPROMISSO, "Reunião", 9, 0).com(Detalhes.nenhum().durando(60)));
    var comum = Item.novo(plano(TipoDeItem.LEMBRETE, "Comum", 9, 30).avisando(Antecedencia.nenhuma()));
    var firme = Item.novo(plano(TipoDeItem.REMEDIO, "Firme", 9, 30).avisando(Antecedencia.nenhuma()));
    var avisos = programar(NENHUMA, reuniao, comum, firme);
    assertEquals(HOJE.atTime(9, 30), primeiro(avisos, comum));
    assertEquals(HOJE.atTime(9, 30), primeiro(avisos, firme));
    var perguntas =
        avisos.stream()
            .filter(a -> a.item().equals(Optional.of(comum.id())))
            .filter(a -> a.passo().equals(Optional.of(Passo.PERGUNTA)))
            .map(Aviso::quando)
            .toList();
    assertEquals(List.of(HOJE.atTime(10, 0)), perguntas);
  }

  private LocalDateTime primeiro(List<Aviso> avisos, Item item) {
    return avisos.stream()
        .filter(aviso -> aviso.item().equals(Optional.of(item.id())))
        .findFirst()
        .orElseThrow()
        .quando();
  }

  @Test
  public void aTarefaEmFocoNaoPerguntaSeComecou() {
    var tarefa = Item.novo(plano(TipoDeItem.TAREFA, "Enviar", 9, 0));
    var sessao =
        SessaoDeFoco.iniciar(
            new Titulo("Enviar"), Alvo.item(tarefa.id(), HOJE), MetodoDeFoco.LIVRE, new Instante(0, 0));
    var fontes = Fontes.de(List.of(tarefa), NENHUMA).comSessao(Optional.of(sessao));
    assertTrue(programacao.programar(fontes, AGORA).isEmpty());
  }
}

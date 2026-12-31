package com.fksoftwares.focaai.domain.aviso;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.foco.*;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class ProgramacaoDeAvisosServiceTest {
  private static final LocalDate HOJE = LocalDate.of(2027, 1, 4);
  private static final LocalDateTime AGORA = HOJE.atTime(8, 0);
  private static final Rotinas NENHUMA = new Rotinas(List.of());
  private final ProgramacaoDeAvisosService programacao = new ProgramacaoDeAvisosService();

  private PlanoDeItem plano(TipoDeItem tipo, String titulo, int hora, int minuto) {
    return PlanoDeItem.de(tipo, new Titulo(titulo)).quando(Quando.em(HOJE, LocalTime.of(hora, minuto)));
  }

  private List<Aviso> programar(Rotinas rotinas, Item... itens) {
    return programacao.programar(Fontes.de(List.of(itens), rotinas), AGORA);
  }

  @Test
  public void oModoDefineComoChega() {
    var push = programar(NENHUMA, Item.novo(plano(TipoDeItem.LEMBRETE, "A", 9, 0).avisando(ModoDeAviso.PUSH)));
    var alarme = programar(NENHUMA, Item.novo(plano(TipoDeItem.LEMBRETE, "A", 9, 0).avisando(ModoDeAviso.OS_DOIS)));
    assertEquals(Intensidade.LEMBRETE, push.get(0).intensidade());
    assertEquals(Intensidade.ALARME, alarme.get(0).intensidade());
    assertEquals(Intensidade.POP_UP, alarme.get(2).intensidade());
    assertEquals(Intensidade.DISCRETO, alarme.get(3).intensidade());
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
    assertEquals(HOJE.atTime(21, 0), avisos.get(0).quando());
    assertTrue(avisos.stream().anyMatch(a -> a.quando().equals(HOJE.plusDays(1).atTime(21, 0))));
  }

  @Test
  public void duranteOCompromissoOComumEsperaEAsPerguntasVaoJunto() {
    var reuniao = Item.novo(plano(TipoDeItem.COMPROMISSO, "Reunião", 9, 0).com(Detalhes.nenhum().durando(60)));
    var comum = Item.novo(plano(TipoDeItem.LEMBRETE, "Comum", 9, 30).avisando(ModoDeAviso.PUSH));
    var firme = Item.novo(plano(TipoDeItem.REMEDIO, "Firme", 9, 30));
    var avisos = programar(NENHUMA, reuniao, comum, firme);
    assertEquals(HOJE.atTime(10, 0), primeiro(avisos, comum));
    assertEquals(HOJE.atTime(9, 30), primeiro(avisos, firme));
    var perguntas =
        avisos.stream()
            .filter(a -> a.item().equals(Optional.of(comum.id())))
            .filter(a -> a.passo().equals(Optional.of(Passo.PERGUNTA)))
            .map(Aviso::quando)
            .toList();
    assertEquals(List.of(HOJE.atTime(10, 10)), perguntas);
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

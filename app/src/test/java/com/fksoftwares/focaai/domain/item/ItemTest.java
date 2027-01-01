package com.fksoftwares.focaai.domain.item;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.Test;

public class ItemTest {
  private static final LocalDate SEGUNDA = LocalDate.of(2027, 1, 4);
  private static final LocalDate SEXTA = SEGUNDA.plusDays(4);
  private final Rotina trabalho =
      Rotina.nova(new Titulo("Trabalho"), Recorrencia.diasUteis(), SEGUNDA);
  private final Rotinas rotinas = new Rotinas(List.of(trabalho));

  private PlanoDeItem plano(TipoDeItem tipo, String titulo) {
    return PlanoDeItem.de(tipo, new Titulo(titulo));
  }

  private Quando segunda(int hora, int minuto) {
    return Quando.em(SEGUNDA, LocalTime.of(hora, minuto));
  }

  private List<Passo> passos(Item item) {
    return item.chamadas(SEGUNDA, Ritmo.padrao()).stream().map(Chamada::passo).collect(Collectors.toList());
  }

  @Test
  public void itemDaRotinaAconteceNosDiasDelaEComecaNoDiaEscolhido() {
    var item = Item.novo(plano(TipoDeItem.MARCO, "Almoço").quando(segunda(13, 0)).naRotina(trabalho.id()));
    assertFalse(item.acontece(SEGUNDA.minusDays(3), rotinas));
    assertTrue(item.acontece(SEXTA, rotinas));
    assertFalse(item.acontece(SEXTA.plusDays(1), rotinas));
  }

  @Test
  public void desligarARotinaUmDiaNaoMexeNosOutros() {
    var item = Item.novo(plano(TipoDeItem.MARCO, "Almoço").quando(segunda(13, 0)).naRotina(trabalho.id()));
    trabalho.ligarEm(SEGUNDA, false);
    assertFalse(item.acontece(SEGUNDA, rotinas));
    assertTrue(item.acontece(SEGUNDA.plusDays(1), rotinas));
    trabalho.ligarEm(SEGUNDA, true);
    assertTrue(item.acontece(SEGUNDA, rotinas));
  }

  @Test
  public void aMadrugadaFechaODiaQuandoAPessoaMarca() {
    var hora = Quando.em(SEGUNDA, LocalTime.of(1, 0));
    var plano = plano(TipoDeItem.COMPROMISSO, "Show");
    assertEquals(
        SEGUNDA.atTime(1, 0),
        Item.novo(plano.quando(hora)).momento(SEGUNDA).orElseThrow());
    assertEquals(
        SEGUNDA.plusDays(1).atTime(1, 0),
        Item.novo(plano.quando(hora.deMadrugada(true))).momento(SEGUNDA).orElseThrow());
  }

  @Test
  public void adiarNaMadrugadaMantemODia() {
    var show =
        Item.novo(
            plano(TipoDeItem.LEMBRETE, "Show")
                .quando(Quando.em(SEGUNDA, LocalTime.of(1, 0)).deMadrugada(true)));
    var umaHora = SEGUNDA.plusDays(1).atTime(1, 0);
    show.adiar(SEGUNDA, umaHora.plusMinutes(30), umaHora);
    assertEquals(Optional.of(SEGUNDA), show.plano().quando().dia());
    assertEquals(umaHora.plusMinutes(30), show.momento(SEGUNDA).orElseThrow());
  }

  @Test
  public void tirarDeUmDiaNaoEPularENaoSePerde() {
    var tarefa = Item.novo(plano(TipoDeItem.TAREFA, "Organizar").quando(segunda(9, 0)));
    tarefa.tirarDoDia(SEGUNDA, SEGUNDA.atTime(8, 0));
    assertFalse(tarefa.acontece(SEGUNDA, rotinas));
    assertTrue(tarefa.chamadas(SEGUNDA, Ritmo.padrao()).isEmpty());
    assertTrue(tarefa.atrasado(SEGUNDA.plusDays(1)));
    tarefa.mudarDeDia(SEXTA);
    assertTrue(tarefa.acontece(SEXTA, rotinas));
  }

  @Test
  public void cadaDiaDaRotinaTemOProprioAndamento() {
    var item = Item.novo(plano(TipoDeItem.REMEDIO, "Vitamina").quando(segunda(8, 0)).naRotina(trabalho.id()));
    item.concluir(SEGUNDA, SEGUNDA.atTime(8, 3));
    assertTrue(item.feito(SEGUNDA));
    assertTrue(item.pendente(SEGUNDA.plusDays(1), rotinas));
  }

  @Test
  public void oQueTemHoraInsisteAteFicarNaBarraEVoltaANoite() {
    var item =
        Item.novo(
            plano(TipoDeItem.LEMBRETE, "Avisar")
                .quando(segunda(17, 5))
                .avisando(Antecedencia.nenhuma()));
    assertEquals(
        List.of(
            Passo.ABERTURA, Passo.PERGUNTA, Passo.INSISTENCIA, Passo.NA_BARRA, Passo.ULTIMA_CHANCE),
        passos(item));
    assertEquals(SEGUNDA.atTime(17, 25), item.chamadas(SEGUNDA, Ritmo.padrao()).get(2).quando());
  }

  @Test
  public void compromissoContaPreparoETrajeto() {
    var item =
        Item.novo(
            plano(TipoDeItem.COMPROMISSO, "Dentista")
                .quando(segunda(15, 30))
                .com(Detalhes.nenhum().durando(60).saindo(15, 20))
                .avisando(Antecedencia.de(10, 5)));
    var chamadas = item.chamadas(SEGUNDA, Ritmo.padrao());
    assertEquals(Passo.PREPARAR, chamadas.get(0).passo());
    assertEquals(SEGUNDA.atTime(14, 55), chamadas.get(0).quando());
    assertEquals(
        List.of(
            Passo.PREPARAR, Passo.NOTIFICACAO_ANTES, Passo.ALARME_ANTES, Passo.SAIR, Passo.PERGUNTA),
        passos(item).subList(0, 5));
    assertEquals(SEGUNDA.atTime(15, 0), chamadas.get(1).quando());
    assertEquals(SEGUNDA.atTime(15, 10), chamadas.get(3).quando());
    assertTrue(
        chamadas.stream()
            .anyMatch(
                chamada ->
                    chamada.passo() == Passo.ABERTURA
                        && chamada.quando().equals(SEGUNDA.atTime(15, 30))));
    assertEquals(SEGUNDA.atTime(16, 30), item.terminaEm(SEGUNDA).orElseThrow());
  }

  @Test
  public void contaAvisaNaVesperaENoDia() {
    var item = Item.novo(plano(TipoDeItem.CONTA, "Internet").quando(segunda(9, 0)));
    var chamadas = item.chamadas(SEGUNDA, Ritmo.padrao());
    assertEquals(
        List.of(Passo.VESPERA, Passo.ABERTURA, Passo.PERGUNTA, Passo.DIA_SEGUINTE), passos(item));
    assertEquals(SEGUNDA.minusDays(1).atTime(9, 0), chamadas.get(0).quando());
    assertEquals(SEGUNDA.atTime(19, 0), chamadas.get(2).quando());
    assertEquals(SEGUNDA.plusDays(1).atTime(9, 0), chamadas.get(3).quando());
  }

  @Test
  public void osDiasDeAvisoDaContaSaoDaPessoa() {
    var plano = plano(TipoDeItem.CONTA, "Internet").quando(segunda(20, 0));
    var chamadas =
        Item.novo(plano.avisando(Antecedencia.emDias(5, 2))).chamadas(SEGUNDA, Ritmo.padrao());
    assertEquals(SEGUNDA.minusDays(5).atTime(20, 0), chamadas.get(0).quando());
    assertEquals(Passo.ALARME_ANTES, chamadas.get(1).passo());
    assertEquals(SEGUNDA.minusDays(2).atTime(20, 0), chamadas.get(1).quando());
    assertEquals(
        List.of(Passo.ABERTURA, Passo.PERGUNTA, Passo.DIA_SEGUINTE),
        passos(Item.novo(plano.avisando(Antecedencia.nenhuma()))));
  }

  @Test
  public void habitoComDuracaoSoPerguntaDepoisQueTermina() {
    var academia =
        Item.novo(
            plano(TipoDeItem.HABITO, "Academia")
                .quando(segunda(18, 0).repetindo(Recorrencia.diaria()))
                .avisando(Antecedencia.nenhuma())
                .com(Detalhes.nenhum().durando(60)));
    var chamadas = academia.chamadas(SEGUNDA, Ritmo.padrao());
    assertEquals(SEGUNDA.atTime(18, 0), chamadas.get(0).quando());
    assertEquals(Passo.PERGUNTA, chamadas.get(1).passo());
    assertEquals(SEGUNDA.atTime(19, 10), chamadas.get(1).quando());
  }

  @Test
  public void academiaAvisaQuandoSeArrumarESairESoPerguntaNoFim() {
    var academia =
        Item.novo(
            plano(TipoDeItem.ACADEMIA, "Academia")
                .quando(segunda(18, 0))
                .avisando(Antecedencia.nenhuma())
                .com(Detalhes.nenhum().durando(60).saindo(20, 10)));
    var chamadas = academia.chamadas(SEGUNDA, Ritmo.padrao());
    assertEquals(
        List.of(Passo.PREPARAR, Passo.SAIR, Passo.ABERTURA, Passo.PERGUNTA),
        chamadas.stream().map(Chamada::passo).limit(4).collect(Collectors.toList()));
    assertEquals(SEGUNDA.atTime(17, 30), chamadas.get(0).quando());
    assertEquals(SEGUNDA.atTime(17, 50), chamadas.get(1).quando());
    assertEquals(SEGUNDA.atTime(19, 10), chamadas.get(3).quando());
  }

  @Test
  public void oQueELeveNaoInsiste() {
    assertEquals(
        List.of(Passo.NOTIFICACAO_ANTES, Passo.ALARME_ANTES, Passo.ABERTURA, Passo.PERGUNTA),
        passos(Item.novo(plano(TipoDeItem.SONO, "Assunto").quando(segunda(16, 0)))));
  }

  @Test
  public void oLazerTocaNoComecoEAvisaAntesDeParar() {
    var jogo = plano(TipoDeItem.LAZER, "Jogar").quando(segunda(16, 0));
    var chamadas =
        Item.novo(jogo.com(Detalhes.nenhum().durando(60))).chamadas(SEGUNDA, Ritmo.padrao());
    assertEquals(
        List.of(
            SEGUNDA.atTime(16, 0),
            SEGUNDA.atTime(16, 50),
            SEGUNDA.atTime(16, 55),
            SEGUNDA.atTime(17, 0),
            SEGUNDA.atTime(17, 10)),
        chamadas.stream().map(Chamada::quando).collect(Collectors.toList()));
    assertEquals(Passo.FIM, chamadas.get(3).passo());
    assertThrows(RegraVioladaException.class, () -> Item.novo(jogo));
  }

  @Test
  public void aTardeEANoiteNaoSaoMadrugada() {
    assertTrue(Quando.em(SEGUNDA, LocalTime.of(12, 59)).deMadrugada(true).madrugada());
    for (var hora : List.of(LocalTime.of(13, 0), LocalTime.of(23, 59)))
      assertFalse(Quando.em(SEGUNDA, hora).deMadrugada(true).madrugada());
  }

  @Test
  public void oQueEDoDiaADiaSoTocaNaHora() {
    assertEquals(
        List.of(Passo.ABERTURA, Passo.PERGUNTA),
        passos(Item.novo(plano(TipoDeItem.CUIDADO, "Água").quando(segunda(16, 0)))));
    assertEquals(
        List.of(Passo.ABERTURA),
        passos(Item.novo(plano(TipoDeItem.MARCO, "Almoço").quando(segunda(12, 0)))));
  }

  @Test
  public void dataEspecialVoltaTodoAno() {
    var item =
        Item.novo(
            plano(TipoDeItem.DATA_ESPECIAL, "Aniversário")
                .quando(segunda(9, 0).repetindo(Recorrencia.anual())));
    assertTrue(item.acontece(SEGUNDA.plusYears(1), rotinas));
    assertFalse(item.acontece(SEGUNDA.plusMonths(1), rotinas));
  }

  @Test
  public void habitoPrecisaDeDiasEContaOQueJaAconteceu() {
    var plano = plano(TipoDeItem.HABITO, "Caminhar").quando(Quando.noDia(SEGUNDA));
    assertThrows(RegraVioladaException.class, () -> Item.novo(plano));
    var item = Item.novo(plano.quando(Quando.noDia(SEGUNDA).repetindo(Recorrencia.diaria())));
    item.concluir(SEGUNDA, SEGUNDA.atTime(8, 0));
    item.concluir(SEXTA, SEXTA.atTime(8, 0));
    assertEquals(2, item.feitosEntre(SEGUNDA, SEXTA));
    assertEquals(1, item.feitosEntre(SEGUNDA.plusDays(1), SEXTA));
  }

  @Test
  public void aRotinaNaoAceitaOQueTemDataPropria() {
    assertThrows(
        RegraVioladaException.class,
        () ->
            Item.novo(
                plano(TipoDeItem.CONTA, "Internet").quando(segunda(9, 0)).naRotina(trabalho.id())));
  }

  @Test
  public void semAvisoAntesAHoraTocaDoMesmoJeito() {
    var plano = plano(TipoDeItem.MARCO, "Almoço").quando(segunda(12, 0));
    assertEquals(
        List.of(Passo.ABERTURA), passos(Item.novo(plano.avisando(Antecedencia.nenhuma()))));
    assertEquals(
        List.of(Passo.ALARME_ANTES, Passo.ABERTURA),
        passos(Item.novo(plano.avisando(Antecedencia.de(0, 20)))));
    assertThrows(RegraVioladaException.class, () -> Antecedencia.emDias(366, 0));
  }

  @Test
  public void acordarSoAvisaAntesDeQuemPede() {
    var plano = plano(TipoDeItem.ACORDAR, "Acordar").quando(segunda(6, 0));
    assertEquals(Passo.ABERTURA, Item.novo(plano).chamadas(SEGUNDA, Ritmo.padrao()).get(0).passo());
    var comAlarme = Item.novo(plano.avisando(Antecedencia.de(0, 10))).chamadas(SEGUNDA, Ritmo.padrao()).get(0);
    assertEquals(Passo.ALARME_ANTES, comAlarme.passo());
    assertEquals(SEGUNDA.atTime(5, 50), comAlarme.quando());
  }

  @Test
  public void assumirMarcaAProximaPerguntaDezMinutosDepois() {
    var item =
        Item.novo(
            plano(TipoDeItem.LEMBRETE, "Avisar")
                .quando(segunda(9, 0))
                .avisando(Antecedencia.nenhuma()));
    item.assumir(SEGUNDA, SEGUNDA.atTime(9, 7, 30));
    assertEquals(SEGUNDA.atTime(9, 17), item.chamadas(SEGUNDA, Ritmo.padrao()).get(1).quando());
  }

  @Test
  public void adiarParaAmanhaMudaODiaEGuardaAContagem() {
    var item = Item.novo(plano(TipoDeItem.LEMBRETE, "Avisar").quando(segunda(9, 0)));
    var registro = item.adiar(SEGUNDA, SEGUNDA.plusDays(1).atTime(9, 0), SEGUNDA.atTime(9, 1));
    assertEquals(TipoDeRegistro.ADIAMENTO, registro.tipo());
    assertFalse(item.acontece(SEGUNDA, rotinas));
    assertTrue(item.acontece(SEGUNDA.plusDays(1), rotinas));
    assertEquals(1, item.adiamentos(SEGUNDA.plusDays(1)));
  }

  @Test
  public void adiarARotinaValeSoNaqueleDia() {
    var item = Item.novo(plano(TipoDeItem.REMEDIO, "Vitamina").quando(segunda(8, 0)).naRotina(trabalho.id()));
    item.adiar(SEGUNDA, SEGUNDA.atTime(8, 30), SEGUNDA.atTime(8, 0));
    assertEquals(SEGUNDA.atTime(8, 30), item.momento(SEGUNDA).orElseThrow());
    assertEquals(SEGUNDA.plusDays(1).atTime(8, 0), item.momento(SEGUNDA.plusDays(1)).orElseThrow());
  }

  @Test
  public void oMarcoTerminadoTrocaAPrevisaoPelaHoraReal() {
    var ponto = Id.novo();
    var item = Item.novo(plano(TipoDeItem.LEMBRETE, "Avisar").quando(segunda(17, 5).depoisDe(ponto)));
    assertFalse(item.liberarApos(Id.novo(), SEGUNDA, SEGUNDA.atTime(16, 40), rotinas));
    assertTrue(item.liberarApos(ponto, SEGUNDA, SEGUNDA.atTime(16, 40), rotinas));
    assertEquals(SEGUNDA.atTime(16, 45), item.momento(SEGUNDA).orElseThrow());
  }

  @Test
  public void revisarMantemEtapasFeitasETrocaAHora() {
    var item =
        Item.novo(
            plano(TipoDeItem.TAREFA, "Enviar").quando(segunda(16, 0)).comEtapas(List.of("Conferir", "Enviar")));
    item.alternarEtapa(SEGUNDA, 0);
    item.adiar(SEGUNDA, SEGUNDA.atTime(18, 0), SEGUNDA.atTime(16, 0));
    item.revisar(item.plano().quando(segunda(17, 0)).comEtapas(List.of("Conferir", "Escrever", "Enviar")));
    assertEquals(1, item.etapas(SEGUNDA).feitas());
    assertEquals(SEGUNDA.atTime(17, 0), item.momento(SEGUNDA).orElseThrow());
    assertEquals(Optional.of("Escrever"), item.proximoPasso(SEGUNDA));
  }

  @Test
  public void feitoFicaNoDiaEmQueFoiFeito() {
    var item = Item.novo(plano(TipoDeItem.TAREFA, "Enviar").quando(Quando.noDia(SEGUNDA)));
    assertTrue(item.atrasado(SEXTA));
    item.concluir(SEXTA, SEXTA.atTime(10, 0));
    assertTrue(item.acontece(SEXTA, rotinas));
    assertFalse(item.acontece(SEGUNDA, rotinas));
    assertFalse(item.atrasado(SEXTA));
  }

  @Test
  public void camposObrigatoriosDependemDoTipo() {
    assertThrows(RegraVioladaException.class, () -> Item.novo(plano(TipoDeItem.COMPROMISSO, "X")));
    assertThrows(RegraVioladaException.class, () -> Item.novo(plano(TipoDeItem.REMEDIO, "X")));
    assertThrows(RegraVioladaException.class, () -> Item.novo(plano(TipoDeItem.CONTA, "X")));
    assertTrue(Item.novo(plano(TipoDeItem.TAREFA, "X")).semData());
  }

  @Test
  public void mudarAHoraDesfazOCombinado() {
    var plano = plano(TipoDeItem.LEMBRETE, "Avisar").quando(segunda(15, 0));
    var item = Item.novo(plano);
    item.combinar(SEGUNDA);
    assertFalse(passos(item).contains(Passo.ALARME_ANTES));
    item.revisar(plano.quando(segunda(17, 0)));
    assertTrue(passos(item).contains(Passo.ALARME_ANTES));
  }
}

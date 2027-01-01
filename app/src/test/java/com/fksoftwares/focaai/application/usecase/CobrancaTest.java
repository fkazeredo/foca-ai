package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.historico.*;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.Test;

/** A conversa de ponta a ponta, do aviso à resposta. */
public class CobrancaTest {
  private final Cenario c = new Cenario();
  private final LocalDate hoje = c.agora.toLocalDate();

  private Id anotar(TipoDeItem tipo, String titulo, int hora, int minuto) {
    return c.app.itens.salvar(
        null,
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(Quando.em(hoje, LocalTime.of(hora, minuto)))
            .avisando(Antecedencia.nenhuma()));
  }

  private List<TipoDeRegistro> historico() {
    return c.app.historico.consultar(Periodo.dia(hoje)).registros().stream()
        .map(Registro::tipo)
        .collect(Collectors.toList());
  }

  @Test
  public void vouFazerAgoraPerguntaDepoisETerminaFeito() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar o Caio", 10, 30);
    c.ate(LocalTime.of(10, 30));
    assertEquals("Avisar o Caio", c.titulo());
    c.agora = hoje.atTime(10, 33);
    c.tocar("Vou fazer agora");
    c.ate(LocalTime.of(10, 43));
    assertEquals("Conseguiu fazer?", c.texto());
    c.tocar("Já fiz");
    assertTrue(c.app.itens.buscar(id).orElseThrow().feito(hoje));
    assertTrue(c.programados.isEmpty());
    assertEquals(List.of(TipoDeRegistro.FEITO, TipoDeRegistro.INICIADO), historico());
  }

  @Test
  public void aindaNaoLevaAAjudaSemAbrirOApp() {
    anotar(TipoDeItem.LEMBRETE, "Avisar o Caio", 10, 30);
    c.ate(LocalTime.of(10, 40));
    c.tocar("Ainda não");
    c.tocar("Falta tempo");
    assertEquals("Faça a versão curta", c.titulo());
    c.tocar("Vou fazer agora");
    assertEquals(Optional.of(Passo.PERGUNTA), c.programados.get(0).passo());
  }

  @Test
  public void ignorarInsisteParaEVoltaANoite() {
    anotar(TipoDeItem.LEMBRETE, "Avisar o Caio", 17, 5);
    c.ate(LocalTime.of(18, 59));
    assertEquals(4, c.mostrados.size());
    c.ate(LocalTime.of(19, 0));
    assertEquals("Ainda há tempo hoje.", c.texto());
    c.tocar("Amanhã");
    assertEquals(hoje.plusDays(1).atTime(17, 5), c.programados.get(0).quando());
  }

  @Test
  public void aSegundaVezQueAdiaPerguntaOQueEstaNoCaminho() {
    anotar(TipoDeItem.TAREFA, "Enviar relatório", 10, 30);
    c.ate(LocalTime.of(10, 30));
    c.tocar("Agora não");
    c.tocar("Em 10 min");
    c.ate(LocalTime.of(10, 40));
    c.tocar("Agora não");
    assertEquals("O que está impedindo?", c.titulo());
  }

  @Test
  public void responderDuasVezesRegistraUma() {
    anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30);
    c.ate(LocalTime.of(10, 30));
    c.tocar("Já fiz");
    c.tocar("Já fiz");
    assertEquals(1, historico().size());
  }

  @Test
  public void soltarTiraDaListaEDeixaRastroNoHistorico() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30);
    c.ate(LocalTime.of(10, 50));
    c.tocar("Desistir");
    assertTrue(c.app.itens.buscar(id).isEmpty());
    assertEquals(List.of(TipoDeRegistro.ABANDONADO), historico());
  }

  @Test
  public void compromissoCanceladoPodeVirarLembrete() {
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 11, 0);
    c.ate(LocalTime.of(11, 0));
    c.tocar("Não vou");
    c.tocar("Me lembre amanhã");
    var itens = c.app.itens.listar();
    assertEquals(1, itens.size());
    assertEquals("Remarcar: Dentista", itens.get(0).titulo());
    assertEquals(
        hoje.plusDays(1).atTime(9, 0),
        c.chamada(itens.get(0).id(), Passo.ABERTURA).orElseThrow().quando());
  }

  @Test
  public void muitasPerguntasViramUmaSo() {
    for (int i = 0; i < 3; i++) anotar(TipoDeItem.LEMBRETE, "Item " + i, 10, 30);
    c.ate(LocalTime.of(10, 40));
    assertEquals("3 itens para confirmar", c.titulo());
  }

  @Test
  public void pararOSomNaoContaComoFeito() {
    var id = anotar(TipoDeItem.REMEDIO, "Vitamina", 10, 30);
    c.ate(LocalTime.of(10, 30));
    c.app.responderAvisos.pararSom(c.naTela.get(0));
    assertEquals(2, c.mostrados.size());
    assertTrue(c.app.itens.buscar(id).orElseThrow().aberto(hoje));
    c.ate(LocalTime.of(10, 40));
    assertEquals("Confirma que foi feito?", c.texto());
  }

  @Test
  public void baterOPontoAntecipaOQueVinhaDepois() {
    var ponto = anotar(TipoDeItem.MARCO, "Ponto", 17, 0);
    var aviso =
        c.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo("Avisar"))
                .quando(Quando.em(hoje, LocalTime.of(17, 5)).depoisDe(ponto)));
    c.agora = hoje.atTime(16, 40);
    c.app.itens.concluir(ponto, hoje);
    assertEquals(hoje.atTime(16, 45), c.chamada(aviso, Passo.ABERTURA).orElseThrow().quando());
  }

  @Test
  public void avisoAntigoDeItemRemarcadoEDescartado() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30);
    var antigo = c.programados.get(0);
    c.app.itens.mudarDeDia(id, hoje.plusDays(1));
    c.avancar(30);
    c.app.responderAvisos.entregar(antigo);
    assertTrue(c.mostrados.isEmpty());
  }

  @Test
  public void avisoAtrasadoPeloSistemaAindaChega() {
    anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30);
    var aviso = c.programados.get(0);
    c.avancar(43);
    c.app.responderAvisos.entregar(aviso);
    assertEquals(1, c.mostrados.size());
  }

  @Test
  public void comTitulosOcultosNadaPessoalAparece() {
    anotar(TipoDeItem.LEMBRETE, "Assunto particular", 10, 30);
    c.app.preferencias.salvar(c.app.preferencias.ler().comTitulosNosAvisos(false));
    c.ate(LocalTime.of(10, 30));
    assertFalse((c.titulo() + c.texto()).contains("particular"));
  }

  @Test
  public void desfazerTiraDoHistoricoEVoltaAAvisar() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar", 15, 0);
    c.app.itens.concluir(id, hoje);
    assertEquals(Optional.empty(), c.chamada(id, Passo.ABERTURA));
    c.app.itens.reabrir(id, hoje);
    assertTrue(historico().isEmpty());
    assertTrue(c.chamada(id, Passo.ABERTURA).isPresent());
  }

  @Test
  public void excluirMantemOQueJaFoiFeitoNoHistorico() {
    var id = anotar(TipoDeItem.TAREFA, "Enviar relatório", 15, 0);
    c.app.itens.concluir(id, hoje);
    c.app.itens.excluir(id);
    assertEquals(1, historico().size());
  }

  private ItemDaRotina marco(Id id, String titulo, int hora) {
    return new ItemDaRotina(
        id,
        PlanoDeItem.de(TipoDeItem.MARCO, new Titulo(titulo))
            .quando(Quando.em(hoje, LocalTime.of(hora, 0))));
  }

  @Test
  public void aRotinaEGravadaJuntoComOQueEstaNela() {
    var nome = new Titulo("Trabalho");
    var rotina =
        c.app.rotinas.salvar(
            null, nome, Recorrencia.diaria(), List.of(marco(null, "Entrada", 9), marco(null, "Saída", 17)));
    var entrada =
        c.app.itens.listar().stream()
            .filter(item -> item.titulo().equals("Entrada"))
            .findFirst()
            .orElseThrow()
            .id();
    c.app.rotinas.salvar(
        rotina, nome, Recorrencia.diaria(), List.of(marco(entrada, "Entrada", 8), marco(null, "Almoço", 12)));
    var titulos =
        c.app.itens.listar().stream().map(Item::titulo).sorted().collect(Collectors.toList());
    assertEquals(List.of("Almoço", "Entrada"), titulos);
    assertEquals(
        Optional.of(LocalTime.of(8, 0)),
        c.app.itens.buscar(entrada).orElseThrow().plano().quando().hora());
    c.app.rotinas.excluir(rotina);
    assertTrue(c.app.itens.listar().isEmpty());
  }

  @Test
  public void aHoraTocaDuranteOCompromissoEAPerguntaEsperaEleAcabar() {
    c.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.COMPROMISSO, new Titulo("Reunião"))
            .quando(Quando.em(hoje, LocalTime.of(11, 0)))
            .com(Detalhes.nenhum().durando(60)));
    anotar(TipoDeItem.LEMBRETE, "Avisar", 11, 30);
    c.ate(LocalTime.of(11, 59));
    assertEquals("Avisar", c.titulo());
    assertNotEquals("Conseguiu fazer?", c.texto());
    c.ate(LocalTime.of(12, 0));
    assertEquals("Conseguiu fazer?", c.texto());
  }

  @Test
  public void soUmaTarefaVemEmPrimeiro() {
    var uma = anotar(TipoDeItem.TAREFA, "Uma", 15, 0);
    var outra = anotar(TipoDeItem.TAREFA, "Outra", 16, 0);
    c.app.itens.porEmPrimeiro(uma, hoje, true);
    c.app.itens.porEmPrimeiro(outra, hoje, true);
    assertFalse(c.app.itens.buscar(uma).orElseThrow().primeiraEm(hoje));
    assertTrue(c.app.itens.buscar(outra).orElseThrow().primeiraEm(hoje));
  }

  @Test
  public void esperandoRespostaVoltaDepoisDeCobrar() {
    var id = anotar(TipoDeItem.ESPERANDO, "Orçamento", 10, 30);
    c.ate(LocalTime.of(10, 30));
    c.tocar("Já cobrei");
    assertEquals(
        hoje.plusDays(3).atTime(19, 0), c.chamada(id, Passo.ABERTURA).orElseThrow().quando());
  }

  @Test
  public void lazerAvisaAntesENaHoraDeParar() {
    c.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.LAZER, new Titulo("Jogar"))
            .quando(Quando.em(hoje, LocalTime.of(20, 0)))
            .com(Detalhes.nenhum().durando(120))
            .avisando(Antecedencia.de(15, 0)));
    c.ate(LocalTime.of(20, 0));
    assertEquals("Chegou a hora. Você combinou parar às 22:00.", c.texto());
    c.tocar("Já comecei");
    c.ate(LocalTime.of(21, 45));
    assertTrue(c.texto().contains("22:00"));
    c.ate(LocalTime.of(22, 0));
    c.tocar("Mais 10 min");
    c.ate(LocalTime.of(22, 10));
    assertEquals("Você combinou parar agora.", c.texto());
    c.agora = hoje.atTime(23, 30);
    assertTrue(c.app.hoje.consultar().faltaConfirmar().isEmpty());
  }

  @Test
  public void deFabricaANotificacaoVemDezMinutosAntesEOAlarmeCinco() {
    c.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo("Avisar"))
            .quando(Quando.em(hoje, LocalTime.of(15, 0))));
    c.ate(LocalTime.of(14, 50));
    assertEquals(Intensidade.LEMBRETE, c.naTela.get(c.naTela.size() - 1).intensidade());
    assertEquals("Daqui a 10 min, às 15:00.", c.texto());
    c.ate(LocalTime.of(14, 55));
    assertEquals(Intensidade.ALARME, c.naTela.get(c.naTela.size() - 1).intensidade());
    assertEquals("Daqui a 5 min, às 15:00.", c.texto());
    c.ate(LocalTime.of(15, 0));
    assertEquals(Intensidade.ALARME, c.naTela.get(c.naTela.size() - 1).intensidade());
  }

  @Test
  public void oAvisoAntesPodeSerDeHorasOuDeDias() {
    c.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo("Avisar"))
            .quando(Quando.em(hoje.plusDays(1), LocalTime.of(15, 0)))
            .avisando(Antecedencia.de(24 * 60, 90)));
    c.ate(LocalTime.of(15, 0));
    assertEquals("É amanhã, às 15:00.", c.texto());
    c.agora = hoje.plusDays(1).atTime(13, 29);
    c.ate(LocalTime.of(13, 30));
    assertEquals("Daqui a 1h30, às 15:00.", c.texto());
  }

  @Test
  public void quemPedeDezMinutosNaoRecebeAvisoAntesDoNovoHorario() {
    var id =
        c.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo("Avisar"))
                .quando(Quando.em(hoje, LocalTime.of(15, 0))));
    c.ate(LocalTime.of(15, 0));
    c.tocar("Agora não");
    c.tocar("Em 10 min");
    assertEquals(Passo.ABERTURA, c.programados.get(0).passo().orElseThrow());
    assertEquals(hoje.atTime(15, 10), c.programados.get(0).quando());
    assertEquals(Optional.empty(), c.chamada(id, Passo.ALARME_ANTES));
  }

  @Test
  public void oAlarmeDeAcordarVoltaAteAPessoaLevantar() {
    var id =
        c.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.ACORDAR, new Titulo("Acordar"))
                .quando(Quando.em(hoje, LocalTime.of(15, 0))));
    assertEquals(Passo.ABERTURA, c.programados.get(0).passo().orElseThrow());
    c.ate(LocalTime.of(15, 5));
    assertEquals(Intensidade.ALARME, c.naTela.get(c.naTela.size() - 1).intensidade());
    assertEquals("Já levantou?", c.texto());
    c.ate(LocalTime.of(15, 10));
    assertEquals(Intensidade.ALARME, c.naTela.get(c.naTela.size() - 1).intensidade());
    c.tocar("Já levantei");
    assertTrue(c.app.itens.buscar(id).orElseThrow().feito(hoje));
    assertTrue(c.programados.isEmpty());
  }

  @Test
  public void oDiaViraAMeiaNoiteSemEsconderOQueFaltouResponder() {
    anotar(TipoDeItem.TAREFA, "Enviar relatório", 15, 0);
    c.agora = hoje.plusDays(1).atTime(0, 1);
    var virou = c.app.hoje.consultar();
    assertEquals(hoje.plusDays(1), virou.dia().data());
    assertEquals(1, virou.faltaConfirmar().size());
    assertTrue(virou.deAntes().isEmpty());
    c.agora = hoje.plusDays(1).atTime(9, 0);
    assertEquals(1, c.app.hoje.consultar().deAntes().size());
  }

  @Test
  public void oQueDeuVontadeVoltaDepoisESoltarNaoContaComoGasto() {
    var amanha = c.agora.plusHours(24);
    c.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.DESEJO, new Titulo("Pedal"))
            .quando(Quando.em(amanha.toLocalDate(), amanha.toLocalTime()))
            .com(Detalhes.nenhum().custando(Dinheiro.reais(600))));
    var aviso = c.programados.get(0);
    assertEquals(amanha, aviso.quando());
    c.agora = aviso.quando();
    c.app.responderAvisos.entregar(aviso);
    c.tocar("Não quero mais");
    var registro =
        c.app.historico.consultar(Periodo.dia(c.agora.toLocalDate())).registros().get(0);
    assertEquals(TipoDeRegistro.COMPRA_DESCARTADA, registro.tipo());
    assertEquals(Dinheiro.ZERO, registro.valor());
  }

  @Test
  public void responderAoAvisoAntesDispensaOAlarmeAntesENuncaODaHora() {
    var id =
        c.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo("Regar as plantas"))
                .quando(Quando.em(hoje, LocalTime.of(15, 0))));
    c.ate(LocalTime.of(14, 50));
    assertTrue(c.chamada(id, Passo.ALARME_ANTES).isPresent());
    c.tocar("Combinado");
    assertTrue(c.chamada(id, Passo.ALARME_ANTES).isEmpty());
    assertEquals(hoje.atTime(15, 0), c.chamada(id, Passo.ABERTURA).orElseThrow().quando());
  }
}

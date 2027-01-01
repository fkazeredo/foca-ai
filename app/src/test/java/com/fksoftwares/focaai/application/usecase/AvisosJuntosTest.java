package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.dia.Conflito;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

/** Dois itens na mesma hora podem chegar em um aviso só. */
public class AvisosJuntosTest {
  private static final LocalDate HOJE = LocalDate.of(2026, 12, 31);
  private final Cenario cenario = new Cenario();

  private Id anotar(TipoDeItem tipo, String nome, int hora, int minuto) {
    return cenario.app.itens.salvar(
        null,
        PlanoDeItem.de(tipo, new Titulo(nome))
            .quando(Quando.em(HOJE, LocalTime.of(hora, minuto)))
            .avisando(Antecedencia.nenhuma()));
  }

  private Runnable juntar() {
    var conflitos = Conflito.juntar(cenario.app.sobreposicoes.proximas());
    assertEquals(1, conflitos.size());
    return cenario.app.sobreposicoes.juntarAvisos(conflitos.get(0));
  }

  private List<Aviso> as(int hora, int minuto) {
    return cenario.programados.stream()
        .filter(aviso -> aviso.quando().equals(HOJE.atTime(hora, minuto)))
        .collect(Collectors.toList());
  }

  private boolean aberto(Id item) {
    return cenario.app.itens.buscar(item).orElseThrow().aberto(HOJE);
  }

  @Test
  public void naMesmaHoraChegaUmAvisoSoComOsDois() {
    var almoco = anotar(TipoDeItem.REFEICAO, "Almoço", 12, 0);
    var consulta = anotar(TipoDeItem.COMPROMISSO, "Consulta", 12, 0);
    assertEquals(2, as(12, 0).size());
    juntar();
    assertTrue(cenario.app.sobreposicoes.proximas().isEmpty());
    assertTrue(cenario.app.hoje.consultar().sobreposicoes().isEmpty());
    assertEquals(1, as(12, 0).size());
    assertEquals(Intensidade.ALARME, as(12, 0).get(0).intensidade());
    cenario.ate(LocalTime.of(12, 0));
    assertEquals(1, cenario.mostrados.size());
    assertTrue(cenario.titulo(), cenario.titulo().contains("Almoço"));
    assertTrue(cenario.titulo(), cenario.titulo().contains("Consulta"));
    cenario.tocar("Já fiz tudo");
    assertFalse(aberto(almoco));
    assertFalse(aberto(consulta));
  }

  @Test
  public void umaDeCadaVezPerguntaDeCadaItem() {
    var almoco = anotar(TipoDeItem.REFEICAO, "Almoço", 12, 0);
    var consulta = anotar(TipoDeItem.COMPROMISSO, "Consulta", 12, 0);
    juntar();
    cenario.ate(LocalTime.of(12, 0));
    cenario.tocar("Uma de cada vez");
    assertEquals(3, cenario.mostrados.size());
    assertEquals(Intensidade.CONVERSA, cenario.naTela.get(1).intensidade());
    cenario.tocar(rotuloDeFeito());
    assertTrue(aberto(almoco) ^ aberto(consulta));
  }

  private String rotuloDeFeito() {
    return Leitura.ler(
        cenario.ultima().respostas().stream()
            .filter(resposta -> resposta.acao() == Acao.FEITO)
            .findFirst()
            .orElseThrow()
            .rotulo());
  }

  @Test
  public void quemJaFoiRespondidoSaiDoAviso() {
    var almoco = anotar(TipoDeItem.REFEICAO, "Almoço", 12, 0);
    anotar(TipoDeItem.COMPROMISSO, "Consulta", 12, 0);
    juntar();
    cenario.agora = HOJE.atTime(11, 50);
    cenario.app.itens.concluir(almoco, HOJE);
    cenario.ate(LocalTime.of(12, 0));
    assertEquals("Consulta", cenario.titulo());
  }

  @Test
  public void emHorasDiferentesCadaUmAvisaNaSua() {
    anotar(TipoDeItem.REFEICAO, "Almoço", 12, 0);
    anotar(TipoDeItem.COMPROMISSO, "Consulta", 12, 10);
    juntar();
    assertEquals(1, as(12, 0).size());
    assertTrue(as(12, 0).get(0).juntos().isEmpty());
    assertTrue(as(12, 10).stream().anyMatch(aviso -> !aviso.juntos().isEmpty()));
  }

  @Test
  public void daParaDesfazerOuSepararDepois() {
    var almoco = anotar(TipoDeItem.REFEICAO, "Almoço", 12, 0);
    anotar(TipoDeItem.COMPROMISSO, "Consulta", 12, 0);
    juntar().run();
    assertEquals(2, as(12, 0).size());
    assertEquals(1, cenario.app.sobreposicoes.proximas().size());
    juntar();
    assertEquals(
        List.of("Consulta"),
        cenario.app.sobreposicoes.avisamJuntoCom(almoco).stream()
            .map(Item::titulo)
            .collect(Collectors.toList()));
    cenario.app.sobreposicoes.separarAvisos(almoco);
    assertEquals(2, as(12, 0).size());
    assertTrue(cenario.app.sobreposicoes.proximas().isEmpty());
    assertTrue(cenario.app.sobreposicoes.avisamJuntoCom(almoco).isEmpty());
  }
}

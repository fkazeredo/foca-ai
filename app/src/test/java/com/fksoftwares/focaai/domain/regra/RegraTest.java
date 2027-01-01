package com.fksoftwares.focaai.domain.regra;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.domain.regra.Ocorrencia.Desfecho;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class RegraTest {
  private static final int UM_DIA = 24 * 60;
  private static final Exemplos EXEMPLOS = momento -> "Tomo um banho";

  /** Quarta-feira. */
  private static final LocalDateTime AGORA = LocalDateTime.of(2027, 3, 3, 22, 10);

  private static final LocalDate HOJE = AGORA.toLocalDate();
  private static final Id JOGO = Id.de("jogo");

  private final List<Ocorrencia> ocorrencias = new ArrayList<>();
  private final List<Regra> guardadas = new ArrayList<>();

  private static Termos termos(Momento momento) {
    return Termos.de(momento, "Tomo um banho");
  }

  private static Impulso compra(long reais) {
    return Impulso.de(Momento.COMPRAR, AGORA).custando(Dinheiro.reais(reais));
  }

  private static Impulso lazer(LocalDateTime quando) {
    return Impulso.de(Momento.LAZER, quando).sobre(JOGO, Virada.dia(quando));
  }

  private Regras regras(LocalDateTime agora) {
    return new Regras(guardadas, EXEMPLOS, agora);
  }

  private Optional<Freada> frear(Impulso impulso) {
    var quando = impulso.quando();
    return new FreioService()
        .avaliar(impulso, regras(quando), new Ocorrencias(ocorrencias, quando));
  }

  private void aconteceu(Impulso impulso, Id regra, Desfecho desfecho) {
    ocorrencias.add(Ocorrencia.de(impulso, regra, desfecho, ""));
  }

  private static String ler(Termos termos) {
    return Leitura.ler(termos.texto());
  }

  @Test
  public void asDeFabricaJaSeguramOsImpulsosMaisComuns() {
    assertTrue(frear(compra(200)).isEmpty());
    assertEquals(UM_DIA, frear(compra(201)).orElseThrow().termos().espera());
    assertEquals(
        30, frear(Impulso.de(Momento.RESPONDER, AGORA)).orElseThrow().termos().espera());
    assertTrue(frear(Impulso.de(Momento.GASTAR_MAIS, AGORA)).isPresent());
    assertTrue(frear(Impulso.de(Momento.PARAR_FOCO, AGORA)).isEmpty());
    assertEquals(Momento.values().length, regras(AGORA).todas().size());
  }

  @Test
  public void maisTempoPassaNaPrimeiraVezEFreiaNaSegunda() {
    assertTrue(frear(lazer(AGORA)).isEmpty());
    aconteceu(lazer(AGORA), null, Desfecho.LIVRE);
    assertTrue(frear(lazer(AGORA.plusMinutes(10))).isPresent());
    assertTrue("à 1h ainda é a mesma noite", frear(lazer(AGORA.plusHours(3))).isPresent());
    assertTrue(frear(lazer(AGORA.plusDays(1))).isEmpty());
  }

  @Test
  public void oQueEstavaDesligadoMudaNaHora() {
    var regra = Regra.nova(termos(Momento.DESISTIR).comExcecoes(0).ligada(false));
    regra.mudar(termos(Momento.DESISTIR).comExcecoes(2), HOJE);
    assertTrue(regra.termos(HOJE).orElseThrow().ligada());
    assertEquals(2, regra.termos(HOJE).orElseThrow().excecoes());
  }

  @Test
  public void saoDuasExcecoesPorSemanaEDepoisOBotaoSome() {
    var regra = Regra.nova(termos(Momento.LAZER));
    guardadas.add(regra);
    assertEquals(2, frear(lazer(AGORA)).orElseThrow().restantes());
    aconteceu(lazer(AGORA.minusDays(2)), regra.id(), Desfecho.EXCECAO);
    aconteceu(lazer(AGORA.minusDays(1)), regra.id(), Desfecho.EXCECAO);
    var sem = frear(lazer(AGORA)).orElseThrow();
    assertEquals(0, sem.restantes());
    assertEquals(Freada.Saida.NENHUMA, sem.saida());
    var segunda = AGORA.plusDays(5);
    assertEquals(2, frear(lazer(segunda)).orElseThrow().restantes());
  }

  @Test
  public void ondeOAppNaoControlaAPortaNaoFecha() {
    assertEquals(Freada.Saida.MESMO_ASSIM, frear(compra(900)).orElseThrow().saida());
  }

  @Test
  public void adiarContaPorTarefaMesmoEmOutroDia() {
    var tarefa = Id.de("tarefa");
    var hoje = Impulso.de(Momento.ADIAR, AGORA).sobre(tarefa, HOJE);
    aconteceu(
        Impulso.de(Momento.ADIAR, AGORA.minusDays(3)).sobre(tarefa, HOJE.minusDays(3)),
        null,
        Desfecho.LIVRE);
    assertTrue(frear(hoje).isPresent());
    assertTrue(frear(hoje.sobre(Id.de("outra"), HOJE)).isEmpty());
  }

  @Test
  public void quemJaEsperouOCombinadoPodeSeguir() {
    var regra = Regra.nova(termos(Momento.DESISTIR));
    guardadas.add(regra);
    var desistir = Impulso.de(Momento.DESISTIR, AGORA).sobre(JOGO, HOJE);
    assertTrue(frear(desistir).orElseThrow().aceitaImprevisto());
    aconteceu(
        Impulso.de(Momento.DESISTIR, AGORA.minusDays(1)).sobre(JOGO, HOJE),
        regra.id(),
        Desfecho.SEGUIDA);
    assertTrue(frear(desistir).isEmpty());
  }

  @Test
  public void apertarValeNaHoraEAfrouxarSoAmanha() {
    var regra = Regra.nova(termos(Momento.LAZER));
    regra.mudar(termos(Momento.LAZER).comExcecoes(1), HOJE);
    assertEquals(1, regra.termos(HOJE).orElseThrow().excecoes());
    regra.mudar(termos(Momento.LAZER).comExcecoes(2), HOJE);
    assertEquals(1, regra.termos(HOJE).orElseThrow().excecoes());
    assertEquals(2, regra.termos(HOJE.plusDays(1)).orElseThrow().excecoes());
    regra.manter(HOJE);
    assertEquals(1, regra.termos(HOJE.plusDays(1)).orElseThrow().excecoes());
  }

  @Test
  public void desligarEApagarTambemEsperamODiaVirar() {
    var regra = Regra.nova(termos(Momento.LAZER));
    regra.mudar(termos(Momento.LAZER).ligada(false), HOJE);
    assertTrue(regra.termos(HOJE).orElseThrow().ligada());
    assertFalse(regra.termos(HOJE.plusDays(1)).orElseThrow().ligada());
    regra.mudar(termos(Momento.LAZER), HOJE.plusDays(1));
    assertTrue("ligar vale na hora", regra.termos(HOJE.plusDays(1)).orElseThrow().ligada());
    regra.apagar(HOJE.plusDays(1));
    assertTrue(regra.termos(HOJE.plusDays(1)).isPresent());
    assertTrue(regra.termos(HOJE.plusDays(2)).isEmpty());
    assertThrows(
        RegraVioladaException.class, () -> regras(AGORA).todas().get(0).apagar(HOJE));
  }

  @Test
  public void mudarTodaCondicaoQueAliviaAfrouxa() {
    var base = termos(Momento.COMPRAR).acimaDe(Dinheiro.reais(100)).esperando(2 * UM_DIA);
    assertTrue(base.acimaDe(Dinheiro.reais(200)).afrouxa(base));
    assertTrue(base.esperando(UM_DIA).afrouxa(base));
    assertTrue(base.depoisDas(LocalTime.of(22, 0)).afrouxa(base));
    assertFalse(base.acimaDe(Dinheiro.reais(50)).afrouxa(base));
    assertFalse(base.depoisDas(null).afrouxa(base.depoisDas(LocalTime.of(22, 0))));
  }

  @Test
  public void aCompraEsperaPeloMenosUmDiaEARegraDizOQueFazer() {
    assertThrows(
        RegraVioladaException.class, () -> termos(Momento.COMPRAR).esperando(60));
    assertThrows(RegraVioladaException.class, () -> Termos.de(Momento.LAZER, " "));
    assertThrows(
        RegraVioladaException.class, () -> termos(Momento.LAZER).comExcecoes(3));
  }

  @Test
  public void aMaisFirmeGanhaEDuasIguaisNaoCabem() {
    guardadas.add(
        Regra.nova(
            termos(Momento.COMPRAR).acimaDe(Dinheiro.reais(1000)).esperando(7 * UM_DIA)));
    assertEquals(UM_DIA, frear(compra(500)).orElseThrow().termos().espera());
    assertEquals(7 * UM_DIA, frear(compra(5000)).orElseThrow().termos().espera());
    assertThrows(
        RegraVioladaException.class,
        () ->
            regras(AGORA)
                .aceitar(null, termos(Momento.COMPRAR).acimaDe(Dinheiro.reais(200))));
  }

  @Test
  public void aRegraSeLePorExtenso() {
    assertEquals(
        "Em vez de pedir mais tempo no lazer pela 2ª vez depois das 22:00, tomo um banho.",
        ler(termos(Momento.LAZER).naVez(2).depoisDas(LocalTime.of(22, 0))));
    assertEquals(
        "Antes de responder no calor do momento, espero 30 minutos.",
        ler(termos(Momento.RESPONDER)));
    for (var regra : regras(AGORA).todas())
      assertTrue(ler(regra.termos(HOJE).orElseThrow()).endsWith("."));
  }

  private Optional<Sugestao> sugerir(List<Impulso> arrependimentos) {
    return new SugestaoService(EXEMPLOS)
        .sugerir(regras(AGORA), new Ocorrencias(ocorrencias, AGORA), arrependimentos);
  }

  @Test
  public void tresVezesEmSeteDiasSugeremLigarARegraComAHoraDoPadrao() {
    var foco = Impulso.de(Momento.PARAR_FOCO, AGORA);
    aconteceu(foco, null, Desfecho.LIVRE);
    aconteceu(Impulso.de(Momento.PARAR_FOCO, AGORA.minusDays(1)), null, Desfecho.LIVRE);
    assertTrue(sugerir(List.of()).isEmpty());
    aconteceu(Impulso.de(Momento.PARAR_FOCO, AGORA.minusDays(2)), null, Desfecho.LIVRE);
    var sugestao = sugerir(List.of()).orElseThrow();
    assertEquals(LocalTime.of(22, 0), sugestao.termos().depoisDas().orElseThrow());
    assertEquals(
        "Você parou o foco no meio 3 vezes nos últimos 7 dias. Sempre depois das 22:00.",
        Leitura.ler(sugestao.motivo()));
    aconteceu(foco, null, Desfecho.SUGESTAO_RECUSADA);
    assertTrue(sugerir(List.of()).isEmpty());
  }

  @Test
  public void comprasRuinsANoiteSugeremEsperarDepoisDaquelaHora() {
    var sugestao = sugerir(List.of(compra(90), compra(150))).orElseThrow();
    assertEquals(LocalTime.of(22, 0), sugestao.termos().depoisDas().orElseThrow());
    assertTrue(sugestao.regra().isEmpty());
    assertTrue("a regra já segura", sugerir(List.of(compra(900), compra(900))).isEmpty());
  }

  @Test
  public void excecoesEsgotadasDuasSemanasSeguidasPedemOutraTroca() {
    var regra = Regra.idDeFabrica(Momento.LAZER);
    for (int semana : List.of(1, 2))
      for (int vez = 0; vez < 2; vez++)
        aconteceu(lazer(AGORA.minusWeeks(semana)), regra, Desfecho.EXCECAO);
    var sugestao = sugerir(List.of()).orElseThrow();
    assertTrue(sugestao.trocar());
    assertEquals(Optional.of(regra), sugestao.regra());
  }

  @Test
  public void todoMomentoTemSugestaoEmTexto() {
    for (var momento : Momento.values()) {
      assertFalse(Leitura.ler(momento.texto()).isBlank());
      var frase = Frase.valueOf("SUGESTAO_" + momento);
      assertFalse(Leitura.de(frase).isBlank());
    }
  }
}

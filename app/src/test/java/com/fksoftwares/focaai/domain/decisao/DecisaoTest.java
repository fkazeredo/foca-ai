package com.fksoftwares.focaai.domain.decisao;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Texto;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Test;

public class DecisaoTest {
  private static final LocalDateTime AGORA = LocalDateTime.of(2027, 3, 1, 20, 15, 42);
  private static final int UM_DIA = 24 * 60;
  private static final Alternativa[] IMPULSO = {
    Alternativa.BEM,
    Alternativa.DESCOBRI_HOJE,
    Alternativa.TENHO_E_FUNCIONA,
    Alternativa.ESPERAR_NAO_MUDA,
    Alternativa.PARCELADO,
    Alternativa.TRANQUILO
  };
  private static final Alternativa[] PENSADO = {
    Alternativa.BEM,
    Alternativa.HA_SEMANAS,
    Alternativa.TENHO_E_NAO_ATENDE,
    Alternativa.ESPERAR_NAO_MUDA,
    Alternativa.JA_SEPARADO,
    Alternativa.TRANQUILO
  };

  private final ParecerService parecer = new ParecerService();

  private static Reflexao responder(Caminho caminho, long reais, Alternativa... respostas) {
    var reflexao =
        Reflexao.sobre(new Dilema(caminho, new Titulo("Fone"), Dinheiro.reais(reais), ""));
    for (var resposta : respostas) reflexao = reflexao.responder(resposta);
    return reflexao;
  }

  private static Contexto semNada() {
    return Contexto.de(Optional.empty(), Retrospecto.de(List.of(), Caminho.COMPRAR));
  }

  private static Contexto com(Termos regra) {
    return Contexto.de(Optional.of(regra), Retrospecto.de(List.of(), Caminho.COMPRAR));
  }

  private static List<String> ler(List<Texto> textos) {
    return textos.stream().map(Leitura::ler).collect(Collectors.toList());
  }

  @Test
  public void compraPorImpulsoRecebeUmNaoComOsFatosQueAPessoaContou() {
    var p = parecer.avaliar(responder(Caminho.COMPRAR, 850, IMPULSO), semNada());
    assertEquals(Veredito.NAO_AGORA, p.veredito());
    assertEquals("Não compre agora.", Leitura.ler(p.titulo()));
    assertEquals(
        List.of(
            "Você descobriu isso hoje.",
            "O que você já tem funciona.",
            "Nada acontece se você esperar.",
            "Você vai assumir uma dívida por isso."),
        ler(p.contra()));
    assertEquals("Isso é vontade, não necessidade.", Leitura.ler(p.conclusao().orElseThrow()));
  }

  @Test
  public void compraPensadaPassa() {
    var p = parecer.avaliar(responder(Caminho.COMPRAR, 850, PENSADO), semNada());
    assertEquals(Veredito.FAZ_SENTIDO, p.veredito());
    assertTrue(p.conclusao().isEmpty());
    assertEquals(3, p.aFavor().size());
  }

  @Test
  public void umFatoGraveBastaMesmoComTudoAFavor() {
    var respostas = PENSADO.clone();
    respostas[4] = Alternativa.FAZ_FALTA;
    var p = parecer.avaliar(responder(Caminho.COMPRAR, 90, respostas), semNada());
    assertEquals(Veredito.NAO_AGORA, p.veredito());
    assertEquals("Esse dinheiro faz falta em outra conta.", ler(p.contra()).get(0));
  }

  @Test
  public void aRegraDaPessoaSeguraMesmoOQueFazSentido() {
    var regra = Termos.de(Momento.COMPRAR, "").acimaDe(Dinheiro.reais(200)).esperando(3 * UM_DIA);
    var compra = responder(Caminho.COMPRAR, 850, PENSADO);
    var p = parecer.avaliar(compra, com(regra));
    assertEquals(Veredito.ESPERE, p.veredito());
    assertEquals(3 * UM_DIA, p.minimoDeEspera());
    assertEquals(7 * UM_DIA, p.minutosDeEspera());
    assertTrue(p.regra().isPresent());
    var depois = parecer.avaliar(compra, com(regra).tendoEsperado(3 * UM_DIA));
    assertEquals(Veredito.FAZ_SENTIDO, depois.veredito());
    assertTrue(depois.regra().isEmpty());
  }

  @Test
  public void oTextoEscritoComRaivaFicaFechadoAteAHora() {
    var d = Decisao.sobre(responder(Caminho.RESPONDER, 0, Alternativa.RAIVA), AGORA);
    d.esperar(30, null, AGORA);
    assertTrue(d.textoFechado(AGORA.plusMinutes(20)));
    assertFalse(d.textoFechado(AGORA.plusMinutes(30)));
    assertEquals(30, d.minutosAte(AGORA.withSecond(0).plusMinutes(30)));
  }

  @Test
  public void aEmocaoAltaPedePausaSejaBoaOuRuim() {
    assertTrue(responder(Caminho.COMPRAR, 50, Alternativa.EMPOLGACAO).pedePausa());
    assertTrue(responder(Caminho.RESPONDER, 0, Alternativa.RAIVA).pedePausa());
    assertFalse(responder(Caminho.COMPRAR, 50, Alternativa.BEM).pedePausa());
  }

  @Test
  public void oLimiteDoModoRuaEntraNaConta() {
    var p =
        parecer.avaliar(
            responder(Caminho.COMPRAR, 100, PENSADO),
            semNada().naRua(Optional.of(Dinheiro.reais(60))));
    assertEquals(
        Texto.de(Frase.PASSA_DO_LIMITE, Dinheiro.reais(40)),
        p.contra().get(0));
  }

  @Test
  public void aPromocaoTrazUmaPerguntaAMais() {
    var r =
        responder(
            Caminho.COMPRAR,
            100,
            Alternativa.BEM,
            Alternativa.HA_DIAS,
            Alternativa.NAO_TENHO,
            Alternativa.ACABA_A_PROMOCAO);
    assertEquals(Pergunta.PRECO_CHEIO, r.perguntaAtual().orElseThrow());
    assertEquals(7, r.quantasPerguntas());
    assertEquals(6, r.voltar().quantasPerguntas());
    assertThrows(RegraVioladaException.class, () -> r.responder(Alternativa.BEM));
  }

  @Test
  public void quemNaoEstaBemNaoRespondeMaisNadaNemRecebeParecer() {
    var r = responder(Caminho.RESPONDER, 0, Alternativa.NAO_ESTOU_BEM);
    assertTrue(r.terminou());
    assertThrows(RegraVioladaException.class, () -> parecer.avaliar(r, semNada()));
  }

  @Test
  public void todoCaminhoTemTextoParaCadaRespostaEParecer() {
    for (var caminho : Caminho.values()) percorrer(responder(caminho, 50));
  }

  private void percorrer(Reflexao r) {
    if (r.naoEstaBem()) return;
    if (r.terminou()) {
      var p = parecer.avaliar(r, semNada());
      Leitura.ler(p.titulo());
      p.contra().forEach(Leitura::ler);
      p.aFavor().forEach(Leitura::ler);
      if (p.veredito() == Veredito.NAO_AGORA) assertFalse(p.contra().isEmpty());
      return;
    }
    var pergunta = r.perguntaAtual().orElseThrow();
    assertFalse(Leitura.ler(pergunta.texto()).isBlank());
    for (var resposta : pergunta.alternativas()) {
      assertFalse(Leitura.ler(resposta.texto()).isBlank());
      percorrer(r.responder(resposta));
    }
  }

  @Test
  public void aEsperaTerminaNaHoraEContaComoEsperada() {
    var d = Decisao.sobre(responder(Caminho.COMPRAR, 850, IMPULSO), AGORA);
    var registro = d.esperar(UM_DIA, PlanoSeVoltar.SAIR_DE_PERTO, AGORA);
    assertEquals(TipoDeRegistro.COMPRA_ADIADA, registro.tipo());
    assertEquals(Fase.EM_ESPERA, d.fase(AGORA));
    var fim = d.voltarEm().orElseThrow();
    assertEquals(LocalDateTime.of(2027, 3, 2, 20, 15), fim);
    assertEquals(Fase.FIM_DA_ESPERA, d.fase(fim));
    assertEquals(1, d.diasAte(fim));
    assertTrue(d.apareceEmHoje(fim.plusDays(2)));
    assertFalse(d.apareceEmHoje(fim.plusDays(3)));
  }

  @Test
  public void quantoMaisCaroMaisTempoOAppSugere() {
    var dias =
        Stream.of(0, 90, 250, 850, 2500, 9000)
            .map(reais -> parecer.avaliar(responder(Caminho.COMPRAR, reais, PENSADO), semNada()))
            .peek(p -> assertEquals(UM_DIA, p.minimoDeEspera()))
            .map(p -> p.minutosDeEspera() / UM_DIA)
            .collect(Collectors.toList());
    assertEquals(List.of(3, 1, 3, 7, 15, 30), dias);
    assertTrue(EsperaDeCompra.DIAS.containsAll(dias));
  }

  @Test
  public void aEsperaDeUmaCompraSoAumenta() {
    var d = Decisao.sobre(responder(Caminho.COMPRAR, 850, IMPULSO), AGORA);
    assertThrows(RegraVioladaException.class, () -> d.esperar(60, null, AGORA));
    d.esperar(3 * UM_DIA, null, AGORA);
    var amanha = AGORA.plusDays(1);
    assertFalse(d.apareceEmHoje(amanha));
    assertThrows(RegraVioladaException.class, () -> d.fazer("Quero", amanha));
    assertThrows(RegraVioladaException.class, () -> d.refletirDeNovo(d.reflexao(), amanha));
    assertThrows(RegraVioladaException.class, () -> d.esperarMais(-1, amanha));
    d.esperarMais(15, amanha);
    var fim = LocalDateTime.of(2027, 3, 19, 20, 15);
    assertEquals(fim, d.voltarEm().orElseThrow());
    assertTrue(d.apareceEmHoje(fim));
    assertThrows(RegraVioladaException.class, () -> d.esperarMais(1, fim));
    d.fazer("", fim);
  }

  @Test
  public void semRespostaEmUmaSemanaAVontadePassou() {
    var d = Decisao.sobre(responder(Caminho.COMPRAR, 850, IMPULSO), AGORA);
    d.esperar(UM_DIA, null, AGORA);
    var fim = d.voltarEm().orElseThrow();
    assertTrue(d.deixarPassar(fim.plusDays(7).minusMinutes(1)).isEmpty());
    var registro = d.deixarPassar(fim.plusDays(30)).orElseThrow();
    assertEquals(TipoDeRegistro.COMPRA_DESCARTADA, registro.tipo());
    assertEquals(fim.plusDays(7), registro.quando());
    assertEquals(Decisao.Escolha.NAO_FAZER, d.escolha());
    var resposta = Decisao.sobre(responder(Caminho.RESPONDER, 0, Alternativa.RAIVA), AGORA);
    resposta.esperar(60, null, AGORA);
    assertTrue(resposta.deixarPassar(AGORA.plusDays(30)).isEmpty());
  }

  @Test
  public void perguntaSeValeuAPenaEmTresDiasESoRepeteUmaVez() {
    var d = Decisao.sobre(responder(Caminho.COMPRAR, 850, IMPULSO), AGORA);
    assertEquals(Dinheiro.reais(850), d.fazer("Quero assim mesmo", AGORA).valor());
    var hora = LocalDateTime.of(2027, 3, 4, 19, 0);
    assertEquals(Fase.GUARDADA, d.fase(hora.minusMinutes(1)));
    assertEquals(Fase.VALEU_A_PENA, d.fase(hora));
    d.avaliar(Avaliacao.AINDA_NAO_SEI, hora);
    assertEquals(hora.plusDays(3), d.voltarEm().orElseThrow());
    d.avaliar(Avaliacao.AINDA_NAO_SEI, hora.plusDays(3));
    assertTrue(d.voltarEm().isEmpty());
    assertTrue(d.avaliacao().isEmpty());
    assertThrows(
        RegraVioladaException.class, () -> d.avaliar(Avaliacao.VALEU, hora.plusDays(4)));
    assertThrows(RegraVioladaException.class, () -> d.naoFazer(hora));
  }

  private static Decisao avaliada(long reais, Avaliacao avaliacao, int dia) {
    var d = Decisao.sobre(responder(Caminho.COMPRAR, reais, IMPULSO), AGORA.plusDays(dia));
    d.fazer("", AGORA.plusDays(dia));
    d.avaliar(avaliacao, AGORA.plusDays(dia + 3L));
    return d;
  }

  @Test
  public void oHistoricoFalaDasUltimasCincoEPesaQuandoAMaioriaNaoValeu() {
    var todas = new ArrayList<Decisao>();
    todas.add(avaliada(500, Avaliacao.NAO_VALEU, 0));
    todas.add(avaliada(320, Avaliacao.NAO_VALEU, 1));
    assertTrue(Retrospecto.de(todas, Caminho.COMPRAR).texto().isEmpty());
    assertEquals(2, Retrospecto.de(todas, Caminho.COMPRAR).arrependimentos().size());
    todas.add(avaliada(90, Avaliacao.VALEU, 2));
    todas.add(avaliada(90, Avaliacao.VALEU, 3));
    todas.add(avaliada(90, Avaliacao.NAO_VALEU, 4));
    var r = Retrospecto.de(todas, Caminho.COMPRAR);
    assertEquals(
        "Das últimas 5 vezes, 3 não valeram a pena.", Leitura.ler(r.texto().orElseThrow()));
    assertTrue(r.pesaContra());
    todas.add(avaliada(90, Avaliacao.VALEU, 5));
    assertFalse(Retrospecto.de(todas, Caminho.COMPRAR).pesaContra());
    assertTrue(Retrospecto.de(todas, Caminho.RESPONDER).texto().isEmpty());
  }
}

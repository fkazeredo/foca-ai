package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.decisao.Alternativa;
import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.decisao.Dilema;
import com.fksoftwares.focaai.domain.decisao.Fase;
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.decisao.Veredito;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.relatorio.Secao;
import com.fksoftwares.focaai.domain.saida.Orcamento;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class DecidirComCalmaTest {
  private static final int UM_DIA = 24 * 60;
  private final Cenario c = new Cenario();

  private static Reflexao compra(String nome, long reais) {
    return Reflexao.reconstituir(
        new Dilema(Caminho.COMPRAR, new Titulo(nome), Dinheiro.reais(reais), ""),
        List.of(
            Alternativa.BEM,
            Alternativa.HA_SEMANAS,
            Alternativa.TENHO_E_NAO_ATENDE,
            Alternativa.ESPERAR_NAO_MUDA,
            Alternativa.JA_SEPARADO,
            Alternativa.TRANQUILO));
  }

  private Id unica() {
    return c.app.decisoes.decisoes().get(0).decisao().id();
  }

  @Test
  public void aCompraSoApareceEmHojeNoFimDaEsperaEAvisaSemDizerDoQueSeTrata() {
    c.app.decisoes.esperar(null, compra("Pedal", 600), UM_DIA, PlanoSeVoltar.SAIR_DE_PERTO);
    assertTrue(c.app.hoje.consultar().decisao().isEmpty());
    var aviso = c.programado(TipoDeAviso.DECISAO);
    assertEquals(c.agora.plusDays(1), aviso.quando());
    c.agora = aviso.quando();
    c.app.responderAvisos.entregar(aviso);
    assertEquals("Uma decisão espera por você", c.titulo());
    assertFalse(c.texto().contains("Pedal"));
    assertEquals(Fase.FIM_DA_ESPERA, c.app.hoje.consultar().decisao().orElseThrow().fase());
    assertFalse(c.temProgramado(TipoDeAviso.DECISAO));
  }

  @Test
  public void desistirEntraNoHistoricoSemContarComoGasto() {
    c.app.decisoes.esperar(null, compra("Pedal", 600), UM_DIA, null);
    c.app.decisoes.desistir(unica());
    assertTrue(c.app.hoje.consultar().decisao().isEmpty());
    var registros =
        c.app.historico.consultar(Periodo.dia(c.agora.toLocalDate())).registros();
    assertTrue(
        registros.stream()
            .anyMatch(
                r ->
                    r.tipo() == TipoDeRegistro.COMPRA_DESCARTADA
                        && r.valor().equals(Dinheiro.ZERO)));
  }

  @Test
  public void cabemTresComprasEParaOutraEntrarUmaSai() {
    for (var nome : List.of("Pedal", "Cadeira", "Relógio"))
      c.app.decisoes.esperar(null, compra(nome, 600), UM_DIA, null);
    var fone = compra("Fone", 300);
    assertFalse(c.app.decisoes.comprasEmEspera().temLugarPara(null));
    assertThrows(
        RegraVioladaException.class, () -> c.app.decisoes.esperar(null, fone, UM_DIA, null));
    assertEquals(3, c.app.decisoes.comprasEmEspera().todas().size());
    var sai = c.app.decisoes.comprasEmEspera().todas().get(0).id();
    c.app.decisoes.trocar(sai, fone, 15 * UM_DIA, null);
    assertEquals(
        List.of("Cadeira", "Relógio", "Fone"),
        c.app.decisoes.comprasEmEspera().todas().stream()
            .map(d -> d.reflexao().dilema().assunto().texto())
            .collect(Collectors.toList()));
  }

  @Test
  public void quemNaoEstaBemGuardaMesmoComTresEmEspera() {
    for (var nome : List.of("Pedal", "Cadeira", "Relógio"))
      c.app.decisoes.esperar(null, compra(nome, 600), UM_DIA, null);
    var outra =
        Reflexao.sobre(new Dilema(Caminho.COMPRAR, new Titulo("Fone"), Dinheiro.ZERO, ""))
            .responder(Alternativa.NAO_ESTOU_BEM);
    c.app.decisoes.esperar(null, outra, UM_DIA, null);
    assertEquals(4, c.app.decisoes.comprasEmEspera().todas().size());
  }

  @Test
  public void aRegraDaPessoaValeMaisQueUmaEsperaCurta() {
    c.app.regras.salvar(
        null, Termos.de(Momento.COMPRAR, "").acimaDe(Dinheiro.reais(500)).esperando(5 * UM_DIA));
    c.app.decisoes.esperar(null, compra("Pedal", 600), UM_DIA, null);
    var espera = c.app.decisoes.decisoes().get(0).decisao().voltarEm().orElseThrow();
    assertEquals(c.agora.plusDays(5), espera);
    c.app.decisoes.esperarMais(unica(), 2);
    assertEquals(c.agora.plusDays(7), c.programado(TipoDeAviso.DECISAO).quando());
  }

  @Test
  public void semRespostaACompraPassaEContaNoRelatorio() {
    c.app.decisoes.esperar(null, compra("Pedal", 600), UM_DIA, null);
    c.avancar(9 * UM_DIA);
    c.app.dias.fechar();
    c.app.dias.fechar();
    assertEquals(Decisao.Escolha.NAO_FAZER, c.app.decisoes.decisoes().get(0).decisao().escolha());
    var passou = c.agora.toLocalDate().minusDays(1);
    var registros = c.app.historico.consultar(Periodo.dia(passou)).registros();
    assertEquals(
        1, registros.stream().filter(r -> r.tipo() == TipoDeRegistro.COMPRA_DESCARTADA).count());
    var relatorio =
        c.app.relatorio.montar(Periodo.mes(passou), EnumSet.of(Secao.DECISOES)).partes();
    assertTrue(
        relatorio.stream()
            .flatMap(parte -> parte.linhas().stream())
            .anyMatch(
                linha ->
                    linha.nome().equals("Compras que você deixou passar")
                        && linha.valor().equals("1")));
  }

  @Test
  public void decidirDeNovoContaOTempoQueJaPassouEUsaAMesmaDecisao() {
    var compra = compra("Pedal", 600);
    assertEquals(Veredito.ESPERE, c.app.decisoes.avaliar(null, compra).veredito());
    c.app.decisoes.esperar(null, compra, UM_DIA, null);
    c.avancar(24 * 60);
    assertEquals(Veredito.FAZ_SENTIDO, c.app.decisoes.avaliar(unica(), compra).veredito());
    c.app.decisoes.fazer(unica(), compra, "");
    assertEquals(1, c.app.decisoes.decisoes().size());
  }

  @Test
  public void duasComprasRuinsQueNenhumaRegraSegurouSugeremUmLimiteMenor() {
    for (var nome : List.of("Tênis", "Relógio"))
      c.app.decisoes.fazer(null, compra(nome, 120), "Quero");
    assertEquals(
        Intensidade.DISCRETO, c.programado(TipoDeAviso.VALEU_A_PENA).intensidade());
    c.agora = c.agora.toLocalDate().plusDays(3).atTime(19, 0);
    var primeira = c.app.hoje.consultar().decisao().orElseThrow();
    assertEquals(Fase.VALEU_A_PENA, primeira.fase());
    c.app.decisoes.responder(primeira.decisao().id(), Avaliacao.NAO_VALEU);
    assertTrue(c.app.hoje.consultar().sugestao().isEmpty());
    var segunda = c.app.hoje.consultar().decisao().orElseThrow();
    c.app.decisoes.responder(segunda.decisao().id(), Avaliacao.NAO_VALEU);
    var sugestao = c.app.hoje.consultar().sugestao().orElseThrow();
    assertEquals(Dinheiro.reais(100), sugestao.termos().limite());
    c.app.regras.aceitar(sugestao);
    assertTrue(c.app.hoje.consultar().sugestao().isEmpty());
    assertTrue(c.app.hoje.consultar().decisao().isEmpty());
  }

  @Test
  public void naRuaOLimiteCombinadoApareceNoParecer() {
    c.app.saidas.iniciar(
        new Orcamento(Dinheiro.reais(100), Dinheiro.reais(40)), LocalTime.of(23, 0), "", 45);
    var contra = c.app.decisoes.avaliar(null, compra("Camiseta", 100)).contra();
    assertTrue(Leitura.ler(contra.get(0)).startsWith("Isso passa em"));
  }
}

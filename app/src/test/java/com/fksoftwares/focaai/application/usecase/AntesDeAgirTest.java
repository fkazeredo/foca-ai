package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class AntesDeAgirTest {
  private final Cenario c = new Cenario();

  private Id anotar(TipoDeItem tipo, String titulo, LocalTime hora) {
    return c.app.itens.salvar(
        null,
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(Quando.em(c.agora.toLocalDate(), hora)));
  }

  private Id jogoAteAsOnze() {
    return c.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.LAZER, new Titulo("Jogo"))
            .quando(Quando.em(c.agora.toLocalDate(), LocalTime.of(10, 30)))
            .com(Detalhes.nenhum().durando(30)));
  }

  private List<String> botoes() {
    return c.ultima().respostas().stream()
        .map(resposta -> Leitura.ler(resposta.rotulo()))
        .collect(Collectors.toList());
  }

  private boolean temRegra(String botao) {
    return c.ultima().respostas().stream()
        .filter(resposta -> Leitura.ler(resposta.rotulo()).equals(botao))
        .findFirst()
        .orElseThrow()
        .temRegra();
  }

  private Impulso impulso(Momento momento, Id item) {
    return c.app.antesDeAgir.impulso(momento).sobre(item, c.agora.toLocalDate());
  }

  @Test
  public void oSegundoPedidoDeTempoAbreARegraESemExcecaoOBotaoSome() {
    var jogo = jogoAteAsOnze();
    c.ate(LocalTime.of(11, 0));
    assertFalse(temRegra("Mais 10 min"));
    c.tocar("Mais 10 min");
    c.ate(LocalTime.of(11, 10));
    assertTrue(temRegra("Mais 10 min"));
    int mostrados = c.mostrados.size();
    c.tocar("Mais 10 min");
    assertEquals("tocar no aviso não passa por cima da regra", mostrados + 1, c.mostrados.size());
    assertTrue(c.app.itens.buscar(jogo).orElseThrow().aberto(c.agora.toLocalDate()));
    for (int vez = 0; vez < 2; vez++)
      c.app.antesDeAgir.abrirExcecao(impulso(Momento.LAZER, jogo), "Falta pouco");
    c.tocar("Mais 10 min");
    assertEquals(List.of("Já parei"), botoes());
    assertThrows(
        RegraVioladaException.class,
        () -> c.app.antesDeAgir.abrirExcecao(impulso(Momento.LAZER, jogo), "Só mais uma"));
  }

  @Test
  public void seguirARegraDoLazerJaEncerraOLazer() {
    var jogo = jogoAteAsOnze();
    c.app.antesDeAgir.passar(impulso(Momento.LAZER, jogo));
    c.app.antesDeAgir.seguir(impulso(Momento.LAZER, jogo));
    assertFalse(c.app.itens.buscar(jogo).orElseThrow().aberto(c.agora.toLocalDate()));
    var regra =
        c.app.regras.regras().stream()
            .filter(em -> em.id().equals(Regra.idDeFabrica(Momento.LAZER)))
            .findFirst()
            .orElseThrow();
    assertEquals(1, regra.seguidas());
    assertEquals(0, regra.excecoes());
  }

  @Test
  public void remedioNuncaPassaPorRegra() {
    anotar(TipoDeItem.REMEDIO, "Vitamina", LocalTime.of(11, 0));
    c.ate(LocalTime.of(11, 0));
    for (int vez = 0; vez < 4; vez++) {
      assertFalse(c.ultima().respostas().stream().anyMatch(r -> r.temRegra()));
      c.tocar("Em 10 min");
      c.ate(c.agora.toLocalTime().plusMinutes(10));
    }
  }

  @Test
  public void oImprevistoPedeRelatoENaoGastaExcecao() {
    var tarefa = anotar(TipoDeItem.TAREFA, "Enviar orçamento", LocalTime.of(11, 0));
    c.app.antesDeAgir.passar(impulso(Momento.ADIAR, tarefa));
    assertThrows(
        RegraVioladaException.class,
        () -> c.app.antesDeAgir.relatarImprevisto(impulso(Momento.ADIAR, tarefa), " "));
    c.app.antesDeAgir.relatarImprevisto(impulso(Momento.ADIAR, tarefa), "Faltou luz");
    assertEquals(
        2, c.app.antesDeAgir.avaliar(impulso(Momento.ADIAR, tarefa)).orElseThrow().restantes());
  }

  @Test
  public void desligarUmaDeFabricaSoValeAmanha() {
    var lazer = Regra.idDeFabrica(Momento.LAZER);
    c.app.regras.ligar(lazer, false);
    var em = c.app.regras.regras();
    assertTrue(em.stream().filter(r -> r.id().equals(lazer)).findFirst().orElseThrow().mudaAmanha());
    c.agora = c.agora.plusDays(1);
    assertFalse(
        c.app.regras.regras().stream()
            .filter(r -> r.id().equals(lazer))
            .findFirst()
            .orElseThrow()
            .termos()
            .ligada());
  }

  @Test
  public void aAjudaMostraATarefaDoDiaEONumeroDasQueCabem() {
    c.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo("Enviar orçamento"))
            .quando(Quando.noDia(c.agora.toLocalDate())));
    anotar(TipoDeItem.COMPROMISSO, "Reunião", LocalTime.of(10, 40));
    var ajuda = c.app.ajuda.consultar();
    assertEquals("Enviar orçamento", ajuda.comecar().orElseThrow().titulo());
    assertEquals("Reunião", ajuda.proximoMarcado().orElseThrow().titulo());
    assertEquals(1, ajuda.quantasCabem());
    assertTrue(ajuda.passo().isPresent());
    assertTrue(ajuda.retomar().isEmpty());
    var tarefa = ajuda.comecar().orElseThrow();
    c.app.itens.guardarPista(tarefa.id(), tarefa.dia(), "Seção 3");
    assertEquals(
        "Enviar orçamento", c.app.ajuda.consultar().retomar().orElseThrow().titulo());
  }
}

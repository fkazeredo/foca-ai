package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.application.port.in.Achado;
import com.fksoftwares.focaai.application.port.in.Guardados.Parte;
import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.decisao.Dilema;
import com.fksoftwares.focaai.domain.decisao.EsperaDeCompra;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class GuardadosTest {
  private final Cenario c = new Cenario();

  private Id anotar(TipoDeItem tipo, String titulo, Quando quando) {
    return c.app.itens.salvar(null, PlanoDeItem.de(tipo, new Titulo(titulo)).quando(quando));
  }

  private List<String> guardados(Parte parte) {
    return c.app.guardados.consultar().itens(parte).stream()
        .map(item -> item.titulo())
        .collect(Collectors.toList());
  }

  @Test
  public void cadaCoisaGuardadaTemOSeuLugar() {
    var hoje = c.agora.toLocalDate();
    anotar(TipoDeItem.LISTA, "Mala", Quando.semData());
    anotar(TipoDeItem.LISTA, "Mercado", Quando.noDia(hoje.plusDays(1)));
    anotar(TipoDeItem.IDEIA, "Gravar um vídeo", Quando.semData());
    var lampada = anotar(TipoDeItem.TAREFA, "Trocar a lâmpada", Quando.semData());
    anotar(TipoDeItem.TAREFA, "Lavar a louça", Quando.noDia(hoje));
    c.app.foco.anotar("Ver o horário do ônibus");
    assertEquals(List.of("Mercado", "Mala"), guardados(Parte.LISTAS));
    assertEquals(List.of("Gravar um vídeo"), guardados(Parte.IDEIAS));
    assertEquals(List.of("Trocar a lâmpada"), guardados(Parte.SEM_DATA));
    assertEquals(2, c.app.guardados.consultar().quantos(Parte.SEM_DATA));
    c.app.itens.concluir(lampada, hoje);
    assertTrue(guardados(Parte.SEM_DATA).isEmpty());
  }

  @Test
  public void oDesejoEmEsperaContaEmDesejosAteTerResposta() {
    var fone = new Dilema(Caminho.COMPRAR, new Titulo("Fone"), Dinheiro.reais(850), "");
    c.app.decisoes.esperar(null, Reflexao.sobre(fone), 7 * EsperaDeCompra.UM_DIA, null);
    var resposta = new Dilema(Caminho.RESPONDER, new Titulo("Caio"), Dinheiro.ZERO, "");
    c.app.decisoes.esperar(null, Reflexao.sobre(resposta), 60, null);
    assertEquals(1, c.app.guardados.consultar().quantos(Parte.DESEJOS));
    assertTrue(c.app.guardados.consultar().itens(Parte.DESEJOS).isEmpty());
    c.app.decisoes.desistir(c.app.guardados.consultar().desejos().todas().get(0).id());
    assertEquals(0, c.app.guardados.consultar().quantos(Parte.DESEJOS));
  }

  @Test
  public void aListaComDiaApareceNeleSemAvisarEDepoisContinuaGuardada() {
    var hoje = c.agora.toLocalDate();
    var mercado = anotar(TipoDeItem.LISTA, "Mercado", Quando.noDia(hoje));
    assertEquals("Mercado", c.app.hoje.consultar().semHora().get(0).titulo());
    assertTrue(c.programados.isEmpty());
    c.agora = hoje.plusDays(1).atTime(9, 0);
    c.app.dias.fechar();
    assertTrue(c.app.hoje.consultar().semHora().isEmpty());
    assertTrue(c.app.hoje.consultar().deAntes().isEmpty());
    assertEquals(List.of("Mercado"), guardados(Parte.LISTAS));
    c.app.itens.concluir(mercado, hoje);
    assertTrue(guardados(Parte.LISTAS).isEmpty());
  }

  @Test
  public void procurarAchaPeloNomeSemAcentoEPoeOQueValeAntes() {
    var hoje = c.agora.toLocalDate();
    var antiga = anotar(TipoDeItem.TAREFA, "Reunião antiga", Quando.noDia(hoje));
    c.app.itens.concluir(antiga, hoje);
    anotar(
        TipoDeItem.COMPROMISSO,
        "Reunião da equipe",
        Quando.em(hoje.minusDays(10), LocalTime.of(10, 0)).repetindo(Recorrencia.diaria()));
    anotar(TipoDeItem.IDEIA, "Outra coisa", Quando.semData());
    var achados = c.app.agenda.procurar("REUNIAO");
    assertEquals(
        List.of("Reunião da equipe", "Reunião antiga"),
        achados.stream().map(achado -> achado.item().titulo()).collect(Collectors.toList()));
    assertEquals(hoje, achados.get(0).item().dia());
    assertEquals(
        List.of(false, true),
        achados.stream().map(Achado::encerrado).collect(Collectors.toList()));
    assertTrue(c.app.agenda.procurar("  ").isEmpty());
  }
}

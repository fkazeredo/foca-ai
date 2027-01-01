package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.relatorio.Documento;
import com.fksoftwares.focaai.domain.relatorio.Documento.Linha;
import com.fksoftwares.focaai.domain.relatorio.Documento.Parte;
import com.fksoftwares.focaai.domain.relatorio.Modelo;
import com.fksoftwares.focaai.domain.relatorio.Secao;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Before;
import org.junit.Test;

public class ConsultarRelatorioTest {
  private static final LocalDate SEGUNDA = LocalDate.of(2027, 1, 4);

  private final Cenario cenario = new Cenario();
  private Id casa;

  private ItemDaRotina item(TipoDeItem tipo, String titulo, int hora) {
    return new ItemDaRotina(
        null,
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(Quando.em(SEGUNDA, LocalTime.of(hora, 0))));
  }

  @Before
  public void montar() {
    cenario.agora = SEGUNDA.atTime(6, 0);
    cenario.app.dias.fechar();
    casa =
        cenario.app.rotinas.salvar(
            null,
            new Titulo("Casa"),
            Recorrencia.diaria(),
            List.of(
                item(TipoDeItem.REMEDIO, "Vitamina", 8),
                item(TipoDeItem.LEMBRETE, "Regar as plantas", 19)));
  }

  private void responder(String titulo, int dias, int hora, Acao acao) {
    var dia = SEGUNDA.plusDays(dias);
    cenario.agora = dia.atTime(hora, 10);
    cenario.app.dias.fechar();
    var id =
        cenario.app.itens.listar().stream()
            .filter(item -> item.titulo().equals(titulo))
            .findFirst()
            .orElseThrow()
            .id();
    cenario.app.itens.responder(id, dia, acao);
  }

  private Documento semana() {
    return cenario.app.relatorio.montar(
        Periodo.semana(SEGUNDA), EnumSet.allOf(Secao.class));
  }

  private Parte parte(Secao secao) {
    return semana().partes().stream()
        .filter(parte -> parte.secao() == secao)
        .findFirst()
        .orElseThrow();
  }

  private List<String> valores(Secao secao) {
    return parte(secao).linhas().stream()
        .map(linha -> linha.nome() + ": " + linha.valor())
        .collect(Collectors.toList());
  }

  @Test
  public void contaOFeitoDoQueEstavaPlanejadoSoNosDiasComRegistro() {
    responder("Vitamina", 0, 8, Acao.FEITO);
    responder("Regar as plantas", 0, 19, Acao.FEITO);
    responder("Vitamina", 1, 8, Acao.FEITO);
    responder("Regar as plantas", 1, 19, Acao.PULAR);
    cenario.agora = SEGUNDA.plusDays(4).atTime(7, 0);
    assertEquals("Feito: 3 de 4", valores(Secao.RESUMO).get(0));
    assertTrue(valores(Secao.RESUMO).contains("Dias com registro: 2"));
    assertEquals(
        List.of(
            "Feito: 3",
            "Iniciado: 0",
            "Pulado: 1",
            "Abandonado: 0",
            "Sem resposta: 0",
            "Adiamentos: 0"),
        valores(Secao.DESFECHOS));
    assertEquals(List.of("Casa: 3 de 4"), valores(Secao.ROTINAS));
    assertEquals(
        List.of("Regar as plantas: 1 de 2", "Vitamina: 2 de 2"), valores(Secao.ITENS));
  }

  @Test
  public void semRespostaApareceESoDepoisDaHora() {
    responder("Vitamina", 0, 8, Acao.FEITO);
    assertEquals("Feito: 1 de 1", valores(Secao.RESUMO).get(0));
    cenario.agora = SEGUNDA.plusDays(1).atTime(7, 0);
    assertEquals("Feito: 1 de 2", valores(Secao.RESUMO).get(0));
    assertTrue(valores(Secao.DESFECHOS).contains("Sem resposta: 1"));
  }

  @Test
  public void mudarARotinaNaoReescreveOPassado() {
    responder("Vitamina", 0, 8, Acao.FEITO);
    cenario.agora = SEGUNDA.plusDays(1).atTime(9, 0);
    cenario.app.dias.fechar();
    cenario.app.rotinas.excluir(casa);
    assertEquals(List.of("Casa: 1 de 2"), valores(Secao.ROTINAS));
  }

  @Test
  public void responderDepoisDaMeiaNoiteContaParaODiaCerto() {
    cenario.agora = SEGUNDA.plusDays(1).atTime(0, 20);
    cenario.app.dias.fechar();
    var regar =
        cenario.app.itens.listar().stream()
            .filter(item -> item.titulo().startsWith("Regar"))
            .findFirst()
            .orElseThrow();
    cenario.app.itens.responder(regar.id(), SEGUNDA, Acao.FEITO);
    var barras = parte(Secao.PLANEJADO_E_FEITO).barras();
    assertEquals(7, barras.size());
    assertEquals(1, barras.get(0).contagem().feitos());
    assertEquals(2, barras.get(0).contagem().planejados());
    assertTrue(barras.get(1).contagem().semDados());
  }

  @Test
  public void oQueFicouParaOutroDiaContaComoFeito() {
    var id =
        cenario.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo("Organizar"))
                .quando(Quando.em(SEGUNDA, LocalTime.of(10, 0))));
    responder("Vitamina", 0, 8, Acao.FEITO);
    cenario.agora = SEGUNDA.plusDays(1).atTime(11, 0);
    cenario.app.dias.fechar();
    cenario.app.itens.responder(id, SEGUNDA.plusDays(1), Acao.FEITO);
    assertTrue(valores(Secao.ITENS).contains("Organizar: 1 de 1"));
  }

  @Test
  public void oRemedioMostraConfirmacoesEDemora() {
    responder("Vitamina", 0, 8, Acao.FEITO);
    var remedio = parte(Secao.REMEDIOS).linhas().get(0);
    assertEquals("1 de 1", remedio.valor());
    assertEquals("Confirmado, em média, 10 min depois da hora", remedio.detalhe());
  }

  @Test
  public void semRegistroNaoViraZero() {
    var resumo = parte(Secao.RESUMO);
    assertTrue(resumo.linhas().isEmpty());
    assertEquals("Sem dados neste período", resumo.apoio());
    assertTrue(parte(Secao.PLANEJADO_E_FEITO).barras().isEmpty());
  }

  @Test
  public void desistirEAbandonoENaoPulo() {
    var id =
        cenario.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo("Organizar"))
                .quando(Quando.em(SEGUNDA, LocalTime.of(7, 0))));
    cenario.agora = SEGUNDA.atTime(9, 0);
    cenario.app.itens.responder(id, SEGUNDA, Acao.SOLTAR);
    assertTrue(valores(Secao.DESFECHOS).contains("Abandonado: 1"));
    assertTrue(valores(Secao.ITENS).contains("Organizar: 0 de 1"));
  }

  @Test
  public void saudeETextoLivreSoSaemQuandoAPessoaMarca() {
    for (var secao : Modelo.COMPLETO.secoes()) assertFalse(secao.name(), secao.reservada());
    for (var secao : Modelo.DIA_A_DIA.secoes()) assertFalse(secao.name(), secao.reservada());
    assertTrue(Modelo.SAUDE.secoes().contains(Secao.SONO));
    assertFalse(Modelo.SAUDE.secoes().contains(Secao.OBSERVACOES));
  }

  @Test
  public void todaParteTemUmaProporcaoEntreZeroECem() {
    responder("Vitamina", 0, 8, Acao.FEITO);
    for (var parte : semana().partes())
      for (var linha : parte.linhas())
        assertTrue(
            parte.titulo(),
            linha.porcento() == Linha.SEM_BARRA
                || (linha.porcento() >= 0 && linha.porcento() <= 100));
  }
}

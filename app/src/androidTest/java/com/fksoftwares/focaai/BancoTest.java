package com.fksoftwares.focaai;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import com.fksoftwares.focaai.adapter.out.persistencia.*;
import com.fksoftwares.focaai.domain.decisao.*;
import com.fksoftwares.focaai.domain.foco.*;
import com.fksoftwares.focaai.domain.historico.*;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.saida.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import org.junit.After;
import org.junit.Test;

/** O que entra no banco precisa voltar igual. */
public class BancoTest {
  private final Banco banco =
      Banco.temporario(ApplicationProvider.<Context>getApplicationContext());
  private final LocalDate hoje = LocalDate.of(2026, 12, 31);

  @After
  public void fechar() {
    banco.close();
  }

  private Item tarefaCompleta() {
    var tarefa =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo("Enviar orçamento"))
                .quando(Quando.em(hoje, LocalTime.of(15, 0)))
                .avisando(Antecedencia.de(20, 0))
                .com(
                    Detalhes.nenhum()
                        .durando(30)
                        .ate(hoje.plusDays(3))
                        .com(Prioridade.ALTA)
                        .descrevendo("Conferir o anexo")
                        .focando(MetodoDeFoco.personalizado(40, 8, 3)))
                .comEtapas(List.of("Abrir", "Enviar")));
    tarefa.alternarEtapa(hoje, 0);
    tarefa.guardarPista(hoje, "Falta o anexo");
    tarefa.porEmPrimeiro(hoje, true);
    return tarefa;
  }

  @Test
  public void tarefaVoltaComEtapasPistaEConclusao() {
    var repositorio = new ItemRoomAdapter(banco);
    var tarefa = tarefaCompleta();
    repositorio.salvar(tarefa);
    var lida = repositorio.buscar(tarefa.id()).orElseThrow();
    assertEquals("Falta o anexo", lida.pista(hoje));
    assertEquals("Enviar", lida.etapas(hoje).proxima().orElseThrow());
    assertEquals(Antecedencia.de(20, 0), lida.plano().antecedencia());
    assertEquals("Conferir o anexo", lida.descricao());
    assertEquals(Prioridade.ALTA, lida.plano().detalhes().prioridade());
    assertEquals(
        MetodoDeFoco.personalizado(40, 8, 3), lida.plano().detalhes().metodo().orElseThrow());
    assertTrue(lida.primeiraEm(hoje));
    assertEquals(hoje.plusDays(3), lida.plano().detalhes().prazo().orElseThrow());
    lida.concluir(hoje, hoje.atTime(15, 7));
    repositorio.salvar(lida);
    var concluida = repositorio.todos().get(0);
    assertEquals(hoje.atTime(15, 7), concluida.respondidoEm(hoje).orElseThrow());
    repositorio.excluir(tarefa.id());
    assertTrue(repositorio.todos().isEmpty());
  }

  @Test
  public void itemDaRotinaVoltaComCadaDiaSeparado() {
    var repositorio = new ItemRoomAdapter(banco);
    var rotina = Id.novo();
    var marco = Id.novo();
    var item =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("Vitamina"))
                .quando(Quando.em(hoje, LocalTime.of(8, 0)).depoisDe(marco))
                .com(Detalhes.nenhum().restando(9))
                .naRotina(rotina));
    item.concluir(hoje, hoje.atTime(8, 2));
    item.adiar(hoje.plusDays(1), hoje.plusDays(1).atTime(8, 30), hoje.plusDays(1).atTime(8, 0));
    repositorio.salvar(item);
    var lido = repositorio.todos().get(0);
    assertTrue(lido.feito(hoje));
    assertEquals(8, lido.plano().detalhes().quantidade());
    assertEquals(
        hoje.plusDays(1).atTime(8, 30), lido.momento(hoje.plusDays(1)).orElseThrow());
    assertEquals(1, lido.adiamentos(hoje.plusDays(1)));
    assertEquals(rotina, lido.plano().rotina().orElseThrow());
    assertEquals(marco, lido.plano().quando().depoisDe().orElseThrow());
  }

  @Test
  public void compromissoVoltaComPreparoETrajeto() {
    var repositorio = new ItemRoomAdapter(banco);
    var aula =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.COMPROMISSO, new Titulo("Aula"))
                .quando(Quando.em(hoje, LocalTime.of(8, 0)).repetindo(Recorrencia.diaria()))
                .com(
                    Detalhes.nenhum()
                        .durando(60)
                        .saindo(5, 20)
                        .anotando("caderno")
                        .custando(Dinheiro.reais(40))));
    repositorio.salvar(aula);
    var lida = repositorio.buscar(aula.id()).orElseThrow();
    assertEquals(hoje.atTime(7, 35), lida.preparaEm(hoje).orElseThrow());
    assertEquals("caderno", lida.plano().detalhes().nota());
    assertTrue(lida.plano().repete());
  }

  @Test
  public void rotinaVoltaComODiaDesligado() {
    var repositorio = new RotinaRoomAdapter(banco);
    var rotina = Rotina.nova(new Titulo("Trabalho"), Recorrencia.diaria(), hoje);
    rotina.ligarEm(hoje, false);
    repositorio.salvar(rotina);
    var lida = repositorio.todas().get(0);
    assertFalse(lida.vale(hoje));
    assertTrue(lida.vale(hoje.plusDays(1)));
    repositorio.excluir(rotina.id());
    assertTrue(repositorio.todas().isEmpty());
  }

  @Test
  public void sessaoSobreviveAoFechamentoDoApp() {
    var repositorio = new SessaoDeFocoRoomAdapter(banco);
    var inicio = new Instante(1_000_000, 50_000);
    var sessao =
        SessaoDeFoco.iniciar(
            new Titulo("Mixar"), Alvo.livre(), MetodoDeFoco.personalizado(30, 7, 3), inicio);
    repositorio.salvar(sessao);
    var lida = repositorio.aberta().orElseThrow();
    assertEquals(20 * 60, lida.restante(new Instante(1_600_000, 650_000)));
    assertEquals(7, lida.metodo().pausa());
  }

  @Test
  public void saidaEncerradaViraModeloDaProxima() {
    var repositorio = new SaidaRoomAdapter(banco);
    var saida =
        Saida.iniciar(
            new Orcamento(Dinheiro.reais(200), Dinheiro.reais(50)), LocalTime.of(1, 0),
            "Voltar cedo", 45, hoje.atTime(20, 0));
    saida.gastar(Id.novo(), Dinheiro.reais(30));
    repositorio.salvar(saida);
    assertEquals(Dinheiro.reais(120), repositorio.aberta().orElseThrow().disponivel());
    repositorio.encerrar(saida);
    assertTrue(repositorio.aberta().isEmpty());
    assertEquals("Voltar cedo", repositorio.ultima().orElseThrow().combinado());
  }

  @Test
  public void decisaoVoltaInteira() {
    var repositorio = new DecisaoRoomAdapter(banco);
    var reflexao =
        Reflexao.reconstituir(
            new Dilema(Caminho.COMPRAR, new Titulo("Fone"), Dinheiro.reais(850), ""),
            List.of(Alternativa.BEM, Alternativa.DESCOBRI_HOJE));
    var decisao = Decisao.sobre(reflexao, hoje.atTime(10, 0));
    decisao.esperar(24 * 60, PlanoSeVoltar.SAIR_DE_PERTO, hoje.atTime(10, 0));
    repositorio.salvar(decisao);
    var lida = repositorio.buscar(decisao.id()).orElseThrow();
    assertEquals(reflexao.respostas(), lida.reflexao().respostas());
    assertEquals(Dinheiro.reais(850), lida.reflexao().dilema().valor());
    assertEquals(PlanoSeVoltar.SAIR_DE_PERTO, lida.plano().orElseThrow());
    assertEquals(hoje.plusDays(1).atTime(10, 0), lida.voltarEm().orElseThrow());
    lida.fazer("Preciso para o trabalho", hoje.atTime(11, 0));
    lida.avaliar(Avaliacao.VALEU, hoje.plusDays(3).atTime(19, 0));
    repositorio.salvar(lida);
    assertEquals(Avaliacao.VALEU, repositorio.todas().get(0).avaliacao().orElseThrow());
  }

  @Test
  public void regraVoltaComAMudancaDeAmanha() {
    var repositorio = new RegraRoomAdapter(banco);
    var termos =
        Termos.de(Momento.COMPRAR, "").acimaDe(Dinheiro.reais(200)).depoisDas(LocalTime.of(22, 0));
    var regra = Regra.nova(termos);
    regra.mudar(termos.ligada(false), hoje);
    repositorio.salvar(regra);
    var lida = repositorio.todas().get(0);
    assertTrue(lida.termos(hoje).orElseThrow().ligada());
    assertFalse(lida.termos(hoje.plusDays(1)).orElseThrow().ligada());
    assertEquals(
        termos.texto().toString(), lida.termos(hoje).orElseThrow().texto().toString());
    repositorio.excluir(regra.id());
    assertTrue(repositorio.todas().isEmpty());
  }

  @Test
  public void aRegraDaVersaoAnteriorTomaOLugarDaDeFabrica() {
    var repositorio = new RegraRoomAdapter(banco);
    var retrato = new RetratoDoBanco(banco);
    var antiga =
        retrato
            .tirar()
            .replace("\"formato\":6", "\"formato\":5")
            .replace("\"ocorrencia\":[],", "")
            .replace(
                "\"regra\":[]", "\"regra\":[{\"id\":\"antiga\",\"centavos\":5000,\"dias\":3}]");
    retrato.recolocar(antiga);
    var lida = repositorio.todas().get(0);
    assertTrue(lida.deFabrica());
    assertEquals(3 * 24 * 60, lida.termos(hoje).orElseThrow().espera());
    assertEquals(Dinheiro.reais(50), lida.termos(hoje).orElseThrow().limite());
  }

  @Test
  public void copiaRestauraTudoEFalhaSemEstragarOQueExiste() {
    var tarefas = new ItemRoomAdapter(banco);
    var historico = new HistoricoRoomAdapter(banco);
    var tarefa = tarefaCompleta();
    tarefas.salvar(tarefa);
    historico.registrar(tarefa.concluir(hoje, hoje.atTime(16, 0)));
    tarefas.salvar(tarefa);
    var retrato = new RetratoDoBanco(banco);
    var copia = retrato.tirar();
    tarefas.excluir(tarefa.id());
    retrato.recolocar(copia);
    assertEquals("Falta o anexo", tarefas.buscar(tarefa.id()).orElseThrow().pista(hoje));
    assertEquals(1, historico.de(Periodo.dia(hoje)).size());
    var antiga =
        copia
            .replace("\"formato\":6", "\"formato\":2")
            .replaceAll("\"(notificacao|alarme)Antes\":\\d+,", "")
            .replaceAll("\"descricao\":\"[^\"]*\",", "")
            .replace("\"nota\":", "\"levar\":")
            .replace("\"ALTA\"", "\"ESSENCIAL\"")
            .replace(
                "\"recorrencia\":",
                "\"todaVez\":0,\"naoPodeFaltar\":1,\"aviso\":\"OS_DOIS\",\"recorrencia\":");
    retrato.recolocar(antiga);
    assertEquals(
        Prioridade.ALTA,
        tarefas.buscar(tarefa.id()).orElseThrow().plano().detalhes().prioridade());
    assertEquals(
        Antecedencia.padrao(),
        tarefas.buscar(tarefa.id()).orElseThrow().plano().antecedencia());
    var estragada = copia.replace("\"registro\":[{", "\"registro\":[{\"coluna_que_nao_existe\":1,");
    assertThrows(RuntimeException.class, () -> retrato.recolocar(estragada));
    assertEquals(1, tarefas.todos().size());
  }
}

package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.dia.Conflito;
import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.Test;

public class ConferirSobreposicoesTest {
  private static final LocalDate AMANHA = LocalDate.of(2027, 1, 1);
  private final Cenario cenario = new Cenario();

  private PlanoDeItem plano(TipoDeItem tipo, String nome, int hora, int minuto, int minutos) {
    return PlanoDeItem.de(tipo, new Titulo(nome))
        .quando(Quando.em(AMANHA, LocalTime.of(hora, minuto)))
        .com(Detalhes.nenhum().durando(minutos));
  }

  private Id anotar(TipoDeItem tipo, String nome, int hora, int minuto, int minutos) {
    return cenario.app.itens.salvar(null, plano(tipo, nome, hora, minuto, minutos));
  }

  private List<Sobreposicao> proximas() {
    return cenario.app.sobreposicoes.proximas();
  }

  @Test
  public void avisaQuandoDoisAcontecemJuntosAteMudarAHora() {
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 9, 0, 60);
    var aula = anotar(TipoDeItem.COMPROMISSO, "Aula", 9, 30, 60);
    var par = proximas().get(0);
    assertEquals("Dentista", par.primeiro().titulo());
    assertEquals("Aula", par.segundo().titulo());
    assertTrue(par.juntos());
    assertEquals(30, par.minutos());
    assertEquals(1, cenario.app.hoje.consultar().sobreposicoes().size());
    assertEquals(1, cenario.app.sobreposicoes.em(Periodo.dia(AMANHA)).size());
    cenario.app.itens.salvar(aula, plano(TipoDeItem.COMPROMISSO, "Aula", 10, 15, 60));
    assertTrue(proximas().isEmpty());
  }

  @Test
  public void muitoPertoEMenosDeQuinzeMinutosContandoOTrajeto() {
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 9, 0, 60);
    var aula = anotar(TipoDeItem.COMPROMISSO, "Aula", 10, 10, 60);
    assertFalse(proximas().get(0).juntos());
    assertEquals(10, proximas().get(0).minutos());
    cenario.app.itens.salvar(
        aula,
        plano(TipoDeItem.COMPROMISSO, "Aula", 10, 40, 0)
            .com(Detalhes.nenhum().durando(60).saindo(10, 40)));
    assertTrue(proximas().get(0).juntos());
    assertTrue(proximas().get(0).porCausaDoTrajeto());
    assertEquals(10, proximas().get(0).minutos());
  }

  @Test
  public void estaCertoAssimNaoAvisaMaisDestePar() {
    cenario.app.rotinas.salvar(
        null,
        new Titulo("Trabalho"),
        Recorrencia.diaria(),
        List.of(
            new ItemDaRotina(null, plano(TipoDeItem.MARCO, "Expediente", 11, 0, 480)),
            new ItemDaRotina(null, plano(TipoDeItem.MARCO, "Almoço", 13, 0, 60)),
            new ItemDaRotina(null, plano(TipoDeItem.LEMBRETE, "Regar as plantas", 19, 0, 0))));
    assertTrue(proximas().isEmpty());
    var aula =
        plano(TipoDeItem.COMPROMISSO, "Aula", 15, 0, 60);
    cenario.app.itens.salvar(null, aula.quando(aula.quando().repetindo(Recorrencia.diaria())));
    assertEquals(1, proximas().size());
    assertTrue(proximas().get(0).umDentroDoOutro());
    cenario.app.sobreposicoes.aceitar(proximas().get(0));
    assertTrue(proximas().isEmpty());
  }

  @Test
  public void naMesmaRotinaSoOQuePassaPorCimaAvisa() {
    cenario.app.rotinas.salvar(
        null,
        new Titulo("Noite"),
        Recorrencia.diaria(),
        List.of(
            new ItemDaRotina(null, plano(TipoDeItem.MARCO, "Jantar", 20, 0, 60)),
            new ItemDaRotina(null, plano(TipoDeItem.LAZER, "Série", 20, 30, 60))));
    assertEquals(1, proximas().size());
  }

  @Test
  public void remedioCabeNoMeioDeQualquerCoisa() {
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 9, 0, 60);
    anotar(TipoDeItem.REMEDIO, "Vitamina", 9, 30, 0);
    assertTrue(proximas().isEmpty());
    anotar(TipoDeItem.LEMBRETE, "Ligar para Caio", 9, 30, 0);
    assertEquals(1, proximas().size());
    assertEquals(0, proximas().get(0).minutos());
  }

  @Test
  public void tarefaELembreteCabemNoMeioDoExpediente() {
    anotar(TipoDeItem.MARCO, "Expediente", 11, 0, 480);
    anotar(TipoDeItem.LEMBRETE, "Regar as plantas", 14, 0, 0);
    anotar(TipoDeItem.TAREFA, "Separar material", 16, 0, 30);
    assertTrue(proximas().isEmpty());
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 15, 0, 45);
    assertEquals(1, proximas().size());
  }

  @Test
  public void oQueJaAcabouNaoPedeMaisNada() {
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 9, 0, 60);
    anotar(TipoDeItem.COMPROMISSO, "Aula", 9, 30, 120);
    cenario.agora = AMANHA.atTime(10, 30);
    assertTrue(proximas().isEmpty());
  }

  @Test
  public void oQueBateComVariosApareceUmaVezSo() {
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 9, 0, 60);
    anotar(TipoDeItem.COMPROMISSO, "Aula", 9, 30, 60);
    anotar(TipoDeItem.COMPROMISSO, "Reunião", 9, 45, 60);
    anotar(TipoDeItem.COMPROMISSO, "Consulta", 15, 0, 60);
    anotar(TipoDeItem.COMPROMISSO, "Entrega", 15, 30, 60);
    assertEquals(4, proximas().size());
    var conflitos = Conflito.juntar(proximas());
    assertEquals(2, conflitos.size());
    assertEquals(3, conflitos.get(0).itens().size());
    assertEquals(3, conflitos.get(0).pares().size());
    assertEquals(2, conflitos.get(1).itens().size());
  }
}

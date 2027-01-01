package com.fksoftwares.focaai;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;
import com.fksoftwares.focaai.adapter.out.persistencia.*;
import com.fksoftwares.focaai.domain.decisao.*;
import com.fksoftwares.focaai.domain.foco.*;
import com.fksoftwares.focaai.domain.dia.Resolucao;
import com.fksoftwares.focaai.domain.historico.*;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.saida.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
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
    assertEquals("Conferir o anexo", lida.plano().detalhes().descricao());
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
                .naRotina(rotina));
    item.concluir(hoje, hoje.atTime(8, 2));
    item.adiar(hoje.plusDays(1), hoje.plusDays(1).atTime(8, 30), hoje.plusDays(1).atTime(8, 0));
    repositorio.salvar(item);
    var lido = repositorio.todos().get(0);
    assertTrue(lido.feito(hoje));
    assertEquals(
        hoje.plusDays(1).atTime(8, 30), lido.momento(hoje.plusDays(1)).orElseThrow());
    assertEquals(1, lido.adiamentos(hoje.plusDays(1)));
    assertEquals(rotina, lido.plano().rotina().orElseThrow());
    assertEquals(marco, lido.plano().quando().depoisDe().orElseThrow());
  }

  @Test
  public void oQueMudouEmUmDiaOuDaliEmDianteVoltaIgualTambemDoBackup() {
    var repositorio = new ItemRoomAdapter(banco);
    var item =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo("Separar material"))
                .quando(Quando.em(hoje, LocalTime.of(8, 0)).repetindo(Recorrencia.diaria()))
                .comEtapas(List.of("Caderno")));
    var plano = item.plano();
    var amanha = hoje.plusDays(1);
    item.revisarAPartirDe(
        hoje.plusDays(3),
        plano.quando(Quando.em(hoje, LocalTime.of(10, 0)).repetindo(Recorrencia.diaria())));
    item.revisarSoEm(
        amanha,
        plano
            .quando(Quando.em(hoje, LocalTime.of(9, 0)))
            .comEtapas(List.of("Caderno", "Caneta")));
    repositorio.salvar(item);
    var retrato = new RetratoDoBanco(banco);
    var copia = retrato.tirar();
    repositorio.excluir(item.id());
    retrato.recolocar(copia);
    var lido = repositorio.buscar(item.id()).orElseThrow();
    assertEquals(hoje.atTime(8, 0), lido.momento(hoje).orElseThrow());
    assertEquals(amanha.atTime(9, 0), lido.momento(amanha).orElseThrow());
    assertEquals(List.of("Caderno", "Caneta"), lido.plano(amanha).etapas());
    assertEquals(
        hoje.plusDays(2).atTime(8, 0), lido.momento(hoje.plusDays(2)).orElseThrow());
    assertEquals(
        hoje.plusDays(3).atTime(10, 0), lido.momento(hoje.plusDays(3)).orElseThrow());
    assertEquals(item.plano(), repositorio.todos().get(0).plano());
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
    rotina.encerrar(hoje.plusDays(5));
    repositorio.salvar(rotina);
    var lida = repositorio.todas().get(0);
    assertFalse(lida.vale(hoje));
    assertTrue(lida.vale(hoje.plusDays(1)));
    assertFalse(lida.vale(hoje.plusDays(5)));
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
    lida.fazer("Preciso para o trabalho", hoje.plusDays(1).atTime(11, 0));
    lida.avaliar(Avaliacao.VALEU, hoje.plusDays(4).atTime(19, 0));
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
            .replace("\"formato\":13", "\"formato\":5")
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
  public void feriadoFicaMarcadoAteAPessoaDesmarcar() {
    var repositorio = new FeriadoRoomAdapter(banco);
    repositorio.salvar(new Feriado(hoje, ""));
    repositorio.salvar(new Feriado(hoje, "Tiradentes"));
    assertEquals(List.of(new Feriado(hoje, "Tiradentes")), repositorio.todos());
    repositorio.excluir(hoje);
    assertTrue(repositorio.todos().isEmpty());
  }

  @Test
  public void oQueFaltaComprarEASobreposicaoVoltamIguaisTambemDoBackup() {
    var faltas = new RemedioEmFaltaRoomAdapter(banco);
    var sobreposicoes = new SobreposicaoRoomAdapter(banco);
    faltas.incluir("Vitamina");
    faltas.incluir("Vitamina");
    faltas.incluir("Pomada");
    sobreposicoes.salvar(Resolucao.reconstituir("um|outro", true));
    var retrato = new RetratoDoBanco(banco);
    var copia = retrato.tirar();
    faltas.tirar("Vitamina");
    assertEquals(List.of("Pomada"), faltas.todos());
    retrato.recolocar(copia);
    assertEquals(List.of("Vitamina", "Pomada"), faltas.todos());
    assertEquals("um|outro", sobreposicoes.todas().get(0).chave());
    assertTrue(sobreposicoes.todas().get(0).avisosJuntos());
  }

  @Test
  public void oBackupDaA2VoltaComOQueFaltaComprar() {
    var itens = new ItemRoomAdapter(banco);
    var vitamina =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("Vitamina"))
                .quando(Quando.em(hoje, LocalTime.of(8, 0))));
    itens.salvar(vitamina);
    var retrato = new RetratoDoBanco(banco);
    var daA2 =
        retrato
            .tirar()
            .replace("\"formato\":13", "\"formato\":9")
            .replace("\"titulo\":\"Vitamina\"", "\"titulo\":\"Vitamina\",\"quantidade\":0")
            .replace(
                "\"remedio_em_falta\":[]",
                "\"estoque\":[{\"chave\":\"vitamina|75\",\"nome\":\"Vitamina\","
                    + "\"miligramas\":\"75\",\"saldo\":6,\"contadoEm\":\"2027-01-01\"}],"
                    + "\"dose\":[{\"item\":\""
                    + vitamina.id()
                    + "\",\"posicao\":0,\"miligramas\":\"75\",\"unidades\":2}]");
    retrato.recolocar(daA2);
    assertEquals("2 x 75 mg", itens.buscar(vitamina.id()).orElseThrow().plano().detalhes().descricao());
    assertEquals(List.of("Vitamina"), new RemedioEmFaltaRoomAdapter(banco).todos());
  }

  /** O que a 1.8 gravava em uma rotina criada na madrugada de sexta: tudo começava na quinta. */
  private static final String DA_VERSAO_ANTERIOR =
      "INSERT INTO item (id, tipo, titulo, dia, hora, recorrencia, rotina, notificacaoAntes,"
          + " alarmeAntes, minutos, preparo, trajeto, nota, descricao, centavos, quantidade,"
          + " prioridade) VALUES ";

  private static String linha(
      String id, String tipo, String dia, String hora, String repete, String rotina, int antes) {
    return String.format(
        "('%s', '%s', '%s', '%s', '%s', '%s', %s, %d, 0, 0, 0, 0, '', '', 0, 0, 'NORMAL')",
        id, tipo, id, dia, hora, repete, rotina == null ? "NULL" : "'" + rotina + "'", antes);
  }

  @Test
  public void atualizarODaVersaoAnteriorMantemTudoECorrigeOsDias() {
    Context contexto = ApplicationProvider.getApplicationContext();
    contexto.deleteDatabase("atualizacao.db");
    var antes = Banco.abrir(contexto, "atualizacao.db");
    var escrita = antes.getOpenHelper().getWritableDatabase();
    voltarParaAVersao6(escrita);
    var criadaEm = LocalDate.now().minusDays(1).toString();
    escrita.execSQL(
        DA_VERSAO_ANTERIOR
            + String.join(
                ", ",
                linha("reuniao", "COMPROMISSO", criadaEm, "10:15", "NENHUMA", "trabalho", 10),
                linha("vitamina", "REMEDIO", "2026-12-20", "08:00", "NENHUMA", "trabalho", 10),
                linha("avulso", "LEMBRETE", "2026-12-28", "00:30", "NENHUMA", null, 10),
                linha("internet", "CONTA", "2026-12-20", "09:00", "MENSAL", null, 0)));
    escrita.execSQL(
        "INSERT INTO andamento (item, dia, estado, respondidoEm, pista, adiamentos, combinado)"
            + " VALUES ('vitamina', '2026-12-22', 'FEITO', '2026-12-22T08:01', '', 0, 0)");
    escrita.execSQL(
        "INSERT INTO rotina (id, nome, dias, inicio) VALUES"
            + " ('trabalho', 'Trabalho', 'SEMANAL:12345', '2026-12-20')");
    escrita.execSQL("DROP TABLE feriado");
    escrita.execSQL("DROP TABLE plano");
    escrita.execSQL("DROP TABLE sobreposicao");
    escrita.execSQL("PRAGMA user_version = 5");
    antes.close();

    var depois = Banco.abrir(contexto, "atualizacao.db");
    var itens = new ItemRoomAdapter(depois);
    assertEquals(4, itens.todos().size());
    assertEquals(LocalDate.now(), inicio(itens, "reuniao"));
    assertEquals(LocalDate.of(2026, 12, 22), inicio(itens, "vitamina"));
    assertTrue(
        itens.buscar(Id.de("vitamina")).orElseThrow().feito(LocalDate.of(2026, 12, 22)));
    assertEquals(LocalDate.of(2026, 12, 29), inicio(itens, "avulso"));
    assertEquals(LocalDate.of(2026, 12, 20), inicio(itens, "internet"));
    assertEquals(
        Antecedencia.emDias(1, 0),
        itens.buscar(Id.de("internet")).orElseThrow().plano().antecedencia());
    assertEquals(1, new RotinaRoomAdapter(depois).todas().size());
    assertTrue(new FeriadoRoomAdapter(depois).todos().isEmpty());
    depois.close();
    contexto.deleteDatabase("atualizacao.db");
  }

  @Test
  public void atualizarMarcaAMadrugadaDasRotinasSemMexerNoResto() {
    Context contexto = ApplicationProvider.getApplicationContext();
    contexto.deleteDatabase("atualizacao.db");
    var antes = Banco.abrir(contexto, "atualizacao.db");
    var escrita = antes.getOpenHelper().getWritableDatabase();
    voltarParaAVersao6(escrita);
    escrita.execSQL(
        DA_VERSAO_ANTERIOR
            + String.join(
                ", ",
                linha("dormir", "SONO", "2026-12-20", "01:00", "NENHUMA", "casa", 10),
                linha("acordar", "ACORDAR", "2026-12-20", "03:30", "NENHUMA", "casa", 10),
                linha("reuniao", "COMPROMISSO", "2026-12-20", "10:15", "NENHUMA", "casa", 10),
                linha("avulso", "LEMBRETE", "2026-12-28", "00:30", "NENHUMA", null, 10)));
    escrita.execSQL(
        "INSERT INTO registro (id, tipo, titulo, dia, quando, segundos, centavos)"
            + " VALUES ('r1', 'FEITO', 'reuniao', '2026-12-22', '2026-12-22T10:20', 0, 0)");
    escrita.execSQL("DROP TABLE sobreposicao");
    escrita.execSQL("PRAGMA user_version = 6");
    antes.close();

    var depois = Banco.abrir(contexto, "atualizacao.db");
    var itens = new ItemRoomAdapter(depois);
    assertEquals(
        Set.of("dormir"),
        itens.todos().stream()
            .filter(item -> item.plano().quando().madrugada())
            .map(item -> item.id().valor())
            .collect(Collectors.toSet()));
    assertEquals(4, itens.todos().size());
    assertEquals(LocalDate.of(2026, 12, 28), inicio(itens, "avulso"));
    var registro =
        new HistoricoRoomAdapter(depois).de(Periodo.dia(LocalDate.of(2026, 12, 22))).get(0);
    assertEquals(LocalDate.of(2026, 12, 22), registro.doDia());
    assertTrue(new PlanejadoRoomAdapter(depois).desde().isEmpty());
    depois.close();
    contexto.deleteDatabase("atualizacao.db");
  }

  @Test
  public void atualizarParaA2DaNomeAoFeriadoEComecoAoLazer() {
    Context contexto = ApplicationProvider.getApplicationContext();
    contexto.deleteDatabase("atualizacao.db");
    var antes = Banco.abrir(contexto, "atualizacao.db");
    var escrita = antes.getOpenHelper().getWritableDatabase();
    semColunas(escrita, "feriado", "nome");
    voltarAContarDoses(escrita);
    escrita.execSQL("INSERT INTO feriado (dia) VALUES ('2027-01-01'), ('2027-04-21')");
    escrita.execSQL(
        "INSERT INTO registro (id, tipo, titulo, dia, quando, segundos, centavos, doDia, assunto)"
            + " VALUES ('r1', 'FERIADO', '', '2027-01-01', '2027-01-01T06:20', 0, 0,"
            + " '2027-01-01', '')");
    escrita.execSQL(
        DA_VERSAO_ANTERIOR
            + String.join(
                ", ",
                linha("jogo", "LAZER", "2027-01-04", "22:00", "DIARIA", null, 10),
                linha("serie", "LAZER", "2027-01-04", "00:30", "DIARIA", null, 10)));
    escrita.execSQL("UPDATE item SET madrugada = 1 WHERE id = 'serie'");
    escrita.execSQL("DROP TABLE sobreposicao");
    escrita.execSQL("PRAGMA user_version = 7");
    antes.close();

    var depois = Banco.abrir(contexto, "atualizacao.db");
    var itens = new ItemRoomAdapter(depois);
    var segunda = LocalDate.of(2027, 1, 4);
    var jogo = itens.buscar(Id.de("jogo")).orElseThrow();
    assertEquals(segunda.atTime(21, 0), jogo.momento(segunda).orElseThrow());
    assertEquals(segunda.atTime(22, 0), jogo.terminaEm(segunda).orElseThrow());
    var serie = itens.buscar(Id.de("serie")).orElseThrow();
    assertEquals(segunda.atTime(23, 30), serie.momento(segunda).orElseThrow());
    assertEquals(segunda.plusDays(1).atTime(0, 30), serie.terminaEm(segunda).orElseThrow());
    assertEquals(
        List.of(
            new Feriado(LocalDate.of(2027, 1, 1), "Ano Novo"),
            new Feriado(LocalDate.of(2027, 4, 21), "")),
        new FeriadoRoomAdapter(depois).todos());
    assertEquals(
        "Ano Novo",
        new HistoricoRoomAdapter(depois)
            .de(Periodo.dia(LocalDate.of(2027, 1, 1)))
            .get(0)
            .titulo());
    depois.close();
    contexto.deleteDatabase("atualizacao.db");
  }

  @Test
  public void atualizarDaA2TrocaOEstoquePeloQueFaltaComprar() {
    Context contexto = ApplicationProvider.getApplicationContext();
    contexto.deleteDatabase("atualizacao.db");
    var antes = Banco.abrir(contexto, "atualizacao.db");
    var escrita = antes.getOpenHelper().getWritableDatabase();
    voltarAContarDoses(escrita);
    escrita.execSQL(
        DA_VERSAO_ANTERIOR
            + String.join(
                ", ",
                linha("vitamina", "REMEDIO", "2027-01-04", "08:00", "DIARIA", null, 10),
                linha("colirio", "REMEDIO", "2027-01-04", "20:00", "DIARIA", null, 10)));
    escrita.execSQL("UPDATE item SET descricao = 'Com comida' WHERE id = 'vitamina'");
    for (var tabela :
        List.of(
            "dose (item TEXT NOT NULL, posicao INTEGER NOT NULL, miligramas TEXT,"
                + " unidades INTEGER NOT NULL, PRIMARY KEY(item, posicao))",
            "estoque (chave TEXT NOT NULL, nome TEXT, miligramas TEXT, saldo INTEGER NOT NULL,"
                + " contadoEm TEXT, PRIMARY KEY(chave))"))
      escrita.execSQL("CREATE TABLE " + tabela);
    escrita.execSQL(
        "INSERT INTO dose VALUES ('vitamina', 0, '75', 1), ('vitamina', 1, '37.5', 2),"
            + " ('colirio', 0, '0', 1)");
    escrita.execSQL(
        "INSERT INTO estoque VALUES ('vitamina|75', 'Vitamina', '75', 40, '2027-01-04'),"
            + " ('vitamina|37.5', 'Vitamina', '37.5', 14, '2027-01-04'),"
            + " ('colirio|0', 'Colirio', '0', 8, '2027-01-04')");
    escrita.execSQL("DROP TABLE plano");
    escrita.execSQL("DROP TABLE sobreposicao");
    escrita.execSQL("CREATE TABLE sobreposicao (chave TEXT NOT NULL, PRIMARY KEY(chave))");
    escrita.execSQL("INSERT INTO sobreposicao VALUES ('um|outro')");
    escrita.execSQL("PRAGMA user_version = 8");
    antes.close();

    var depois = Banco.abrir(contexto, "atualizacao.db");
    var itens = new ItemRoomAdapter(depois);
    assertEquals(2, itens.todos().size());
    assertEquals(
        "Com comida\n1 x 75 mg + 2 x 37,5 mg",
        itens.buscar(Id.de("vitamina")).orElseThrow().plano().detalhes().descricao());
    assertEquals("", itens.buscar(Id.de("colirio")).orElseThrow().plano().detalhes().descricao());
    assertEquals(List.of("Vitamina"), new RemedioEmFaltaRoomAdapter(depois).todos());
    var decidida = new SobreposicaoRoomAdapter(depois).todas().get(0);
    assertEquals("um|outro", decidida.chave());
    assertFalse(decidida.avisosJuntos());
    try (var sobras =
        depois.query(
            "SELECT name FROM sqlite_master WHERE name IN ('dose', 'estoque', 'item_novo')",
            null)) {
      assertEquals(0, sobras.getCount());
    }
    depois.close();
    contexto.deleteDatabase("atualizacao.db");
  }

  private static void anotarDesejos(SupportSQLiteDatabase banco, LocalDate amanha) {
    banco.execSQL(
        DO_BANCO_11
            + String.join(
                ", ",
                "('pedal', 'DESEJO', 'Pedal', '" + amanha + "', '19:00', 85000, 'Azul'" + RESTO,
                "('cadeira', 'DESEJO', 'Cadeira', '2026-01-02', '19:00', 0, ''" + RESTO,
                "('relogio', 'DESEJO', 'Relógio', '2026-01-02', '19:00', 9000, ''" + RESTO,
                "('louca', 'TAREFA', 'Lavar a louça', NULL, NULL, 0, ''" + RESTO));
    banco.execSQL(
        "INSERT INTO andamento (item, dia, estado, respondidoEm, adiamentos, combinado) VALUES"
            + " ('relogio', '1970-01-01', 'FEITO', '2026-01-03T10:00', 0, 0)");
  }

  private static final String DO_BANCO_11 =
      "INSERT INTO item (id, tipo, titulo, dia, hora, centavos, descricao, recorrencia,"
          + " notificacaoAntes, alarmeAntes, minutos, preparo, trajeto, nota, prioridade) VALUES ";

  private static final String RESTO = ", 'NENHUMA', 0, 0, 0, 0, 0, '', 'NORMAL')";

  private static void conferirDesejos(Banco banco, LocalDate amanha) {
    var itens = new ItemRoomAdapter(banco).todos();
    assertEquals(1, itens.size());
    assertEquals("Lavar a louça", itens.get(0).titulo());
    var decisoes = new DecisaoRoomAdapter(banco);
    assertEquals(3, decisoes.todas().size());
    var pedal = decisoes.buscar(Id.de("pedal")).orElseThrow();
    assertEquals(amanha.atTime(19, 0), pedal.voltarEm().orElseThrow());
    assertEquals(Dinheiro.reais(850), pedal.reflexao().dilema().valor());
    assertEquals("Azul", pedal.reflexao().dilema().detalhe());
    var agora = LocalDateTime.now();
    assertEquals(Fase.EM_ESPERA, pedal.fase(agora));
    var cadeira = decisoes.buscar(Id.de("cadeira")).orElseThrow();
    assertEquals(Fase.FIM_DA_ESPERA, cadeira.fase(agora));
    assertTrue(cadeira.deixarPassar(agora).isEmpty());
    var relogio = decisoes.buscar(Id.de("relogio")).orElseThrow();
    assertEquals(Decisao.Escolha.FAZER, relogio.escolha());
    assertEquals(Fase.GUARDADA, relogio.fase(agora));
  }

  @Test
  public void osDesejosViramComprasEmEsperaNaAtualizacao() {
    Context contexto = ApplicationProvider.getApplicationContext();
    contexto.deleteDatabase("atualizacao.db");
    var amanha = LocalDate.now().plusDays(1);
    var antes = Banco.abrir(contexto, "atualizacao.db");
    var escrita = antes.getOpenHelper().getWritableDatabase();
    anotarDesejos(escrita, amanha);
    escrita.execSQL("PRAGMA user_version = 11");
    antes.close();
    var depois = Banco.abrir(contexto, "atualizacao.db");
    conferirDesejos(depois, amanha);
    depois.close();
    contexto.deleteDatabase("atualizacao.db");
  }

  @Test
  public void osDesejosDeUmBackupAnteriorTambemViramComprasEmEspera() {
    var amanha = LocalDate.now().plusDays(1);
    anotarDesejos(banco.getOpenHelper().getWritableDatabase(), amanha);
    var retrato = new RetratoDoBanco(banco);
    retrato.recolocar(retrato.tirar().replace("\"formato\":13", "\"formato\":12"));
    conferirDesejos(banco, amanha);
  }

  /** Até a versão 8, o item tinha uma coluna a mais. */
  private static void voltarAContarDoses(SupportSQLiteDatabase banco) {
    banco.execSQL("ALTER TABLE item ADD COLUMN `quantidade` INTEGER NOT NULL DEFAULT 0");
    banco.execSQL("DROP TABLE remedio_em_falta");
  }

  /** Recria as tabelas como eram antes da versão 7 do banco. */
  private static void voltarParaAVersao6(SupportSQLiteDatabase banco) {
    semColunas(banco, "item", "madrugada", "ultimoDia");
    voltarAContarDoses(banco);
    semColunas(banco, "rotina", "ultimoDia");
    semColunas(banco, "feriado", "nome");
    semColunas(banco, "registro", "doDia", "assunto");
    banco.execSQL("DROP TABLE planejado");
    banco.execSQL("DROP TABLE fechamento");
  }

  private static void semColunas(SupportSQLiteDatabase banco, String tabela, String... colunas) {
    var comandos = new ArrayList<String>();
    try (var lidos =
        banco.query(
            "SELECT sql FROM sqlite_master WHERE tbl_name = '"
                + tabela
                + "' AND sql IS NOT NULL ORDER BY type DESC")) {
      while (lidos.moveToNext()) comandos.add(lidos.getString(0));
    }
    var tabelaAntiga = comandos.get(0);
    for (var coluna : colunas)
      tabelaAntiga = tabelaAntiga.replaceFirst(", `" + coluna + "` [^,)]*", "");
    banco.execSQL("DROP TABLE " + tabela);
    banco.execSQL(tabelaAntiga);
    comandos.stream().skip(1).forEach(banco::execSQL);
  }

  @Test
  public void madrugadaEDiaForaVoltamIguais() {
    var repositorio = new ItemRoomAdapter(banco);
    var item =
        Item.novo(
            PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("Vitamina"))
                .quando(
                    Quando.em(hoje, LocalTime.of(2, 0))
                        .deMadrugada(true)
                        .repetindo(Recorrencia.diaria())));
    item.tirarDoDia(hoje.plusDays(1), hoje.atTime(10, 0));
    item.encerrar(hoje.plusDays(9), hoje.atTime(10, 0));
    repositorio.salvar(item);
    var lido = repositorio.buscar(item.id()).orElseThrow();
    assertEquals(hoje.plusDays(1).atTime(2, 0), lido.momento(hoje).orElseThrow());
    assertTrue(lido.fora(hoje.plusDays(1)));
    assertFalse(lido.fora(hoje));
    assertEquals(hoje.plusDays(8), lido.ultimoDia().orElseThrow());
  }

  @Test
  public void oPlanoDeCadaDiaFicaGuardado() {
    var repositorio = new PlanejadoRoomAdapter(banco);
    repositorio.fechar(hoje, List.of());
    assertEquals(hoje.plusDays(1), repositorio.desde().orElseThrow());
    var vitamina =
        new Planejado(
            hoje.plusDays(1),
            Id.novo(),
            "Vitamina",
            "REMEDIO",
            "Casa",
            hoje.plusDays(1).atTime(8, 0),
            0,
            true);
    repositorio.fechar(hoje.plusDays(1), List.of(vitamina));
    assertEquals(hoje.plusDays(1), repositorio.fechadoAte().orElseThrow());
    var lido = repositorio.entre(hoje, hoje.plusDays(3)).get(0);
    assertEquals(vitamina.item(), lido.item());
    assertEquals("Casa", lido.rotina());
    assertEquals(vitamina.previsto(), lido.previsto());
  }

  private static LocalDate inicio(ItemRoomAdapter itens, String id) {
    return itens.buscar(Id.de(id)).orElseThrow().plano().quando().dia().orElseThrow();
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
            .replace("\"formato\":13", "\"formato\":2")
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

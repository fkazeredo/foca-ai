package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Leva os dados de uma versão para a seguinte. Nada do que a pessoa anotou se perde. */
final class Migracoes {
  /** O dia passou a virar à meia-noite e há feriados. */
  static final Migration DE_5_PARA_6 =
      new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase banco) {
          banco.execSQL("CREATE TABLE IF NOT EXISTS `feriado` (`dia` TEXT NOT NULL, PRIMARY KEY(`dia`))");
          corrigirDias(banco, LocalDate.now());
        }
      };

  /** A madrugada virou uma escolha de cada item, e o plano de cada dia passou a ser guardado. */
  static final Migration DE_6_PARA_7 =
      new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase banco) {
          banco.execSQL("ALTER TABLE item ADD COLUMN `madrugada` INTEGER NOT NULL DEFAULT 0");
          banco.execSQL("ALTER TABLE item ADD COLUMN `ultimoDia` TEXT");
          banco.execSQL("ALTER TABLE rotina ADD COLUMN `ultimoDia` TEXT");
          banco.execSQL("ALTER TABLE registro ADD COLUMN `doDia` TEXT");
          banco.execSQL("ALTER TABLE registro ADD COLUMN `assunto` TEXT NOT NULL DEFAULT ''");
          banco.execSQL(
              "CREATE TABLE IF NOT EXISTS `planejado` (`dia` TEXT NOT NULL, `item` TEXT NOT NULL,"
                  + " `titulo` TEXT, `assunto` TEXT, `rotina` TEXT, `previsto` TEXT,"
                  + " `minutos` INTEGER NOT NULL, `repete` INTEGER NOT NULL,"
                  + " PRIMARY KEY(`dia`, `item`))");
          banco.execSQL(
              "CREATE TABLE IF NOT EXISTS `fechamento` (`id` INTEGER NOT NULL, `desde` TEXT,"
                  + " `ate` TEXT, PRIMARY KEY(`id`))");
          marcarMadrugadas(banco);
        }
      };

  /** O feriado passou a ter nome, e o lazer, hora para começar. */
  static final Migration DE_7_PARA_8 =
      new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase banco) {
          banco.execSQL("ALTER TABLE feriado ADD COLUMN `nome` TEXT NOT NULL DEFAULT ''");
          banco.execSQL(
              "CREATE TABLE IF NOT EXISTS `sobreposicao` (`chave` TEXT NOT NULL,"
                  + " PRIMARY KEY(`chave`))");
          ajustarParaA2(banco);
        }
      };

  /** Com quantos dias de sobra a 2.0.0 avisava, se a pessoa não mudou. */
  static final int DIAS_DE_SOBRA = 7;

  /**
   * O remédio deixou de ter estoque. Quem diz o que falta comprar é a pessoa.
   *
   * @param diasDeSobra o que ela escolheu na 2.0.0, para levar o que já estava acabando
   */
  static Migration de8Para9(int diasDeSobra) {
    return new Migration(8, 9) {
      @Override
      public void migrate(@NonNull SupportSQLiteDatabase banco) {
        banco.execSQL(
            "CREATE TABLE IF NOT EXISTS `remedio_em_falta` (`nome` TEXT NOT NULL,"
                + " PRIMARY KEY(`nome`))");
        criarEstoque(banco);
        deixarOEstoque(banco, diasDeSobra);
        tirarQuantidadeDoItem(banco);
      }
    };
  }

  /** O que se repete passou a poder mudar em um dia só ou de um dia em diante. */
  static final Migration DE_9_PARA_10 =
      new Migration(9, 10) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase banco) {
          banco.execSQL(
              "CREATE TABLE IF NOT EXISTS `plano` (`item` TEXT NOT NULL, `alcance` TEXT NOT NULL,"
                  + " `valeEm` TEXT NOT NULL, `tipo` TEXT, `titulo` TEXT, `dia` TEXT,"
                  + " `hora` TEXT, `depoisDe` TEXT, `recorrencia` TEXT, `rotina` TEXT,"
                  + " `madrugada` INTEGER NOT NULL DEFAULT 0, `notificacaoAntes` INTEGER NOT NULL,"
                  + " `alarmeAntes` INTEGER NOT NULL, `minutos` INTEGER NOT NULL,"
                  + " `preparo` INTEGER NOT NULL, `trajeto` INTEGER NOT NULL, `nota` TEXT,"
                  + " `descricao` TEXT, `prazo` TEXT, `centavos` INTEGER NOT NULL,"
                  + " `prioridade` TEXT, `metodo` TEXT,"
                  + " PRIMARY KEY(`item`, `alcance`, `valeEm`))");
        }
      };

  /** Dois itens que batem passaram a poder avisar juntos. */
  static final Migration DE_10_PARA_11 =
      new Migration(10, 11) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase banco) {
          banco.execSQL(
              "ALTER TABLE sobreposicao ADD COLUMN `juntos` INTEGER NOT NULL DEFAULT 0");
        }
      };

  /** O tipo que só existiu até a 2.2. */
  static final String DESEJO = "DESEJO";

  /** O que a pessoa pensa em comprar deixou de ser um item e virou uma decisão em espera. */
  static final Migration DE_11_PARA_12 =
      new Migration(11, 12) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase banco) {
          levarDesejos(banco, LocalDateTime.now());
        }
      };

  /**
   * Cada um volta a perguntar na data que já tinha. O identificador é o mesmo, para o histórico
   * continuar ligado a ele. Serve para o banco aberto e para um backup do formato 12 ou anterior.
   */
  static void levarDesejos(SupportSQLiteDatabase banco, LocalDateTime instante) {
    var agora = instante.withSecond(0).withNano(0).toString();
    banco.execSQL(
        "INSERT OR IGNORE INTO decisao (id, caminho, assunto, centavos, detalhe, respostas,"
            + " escolha, quando, voltarEm, plano, razao, diasEsperados, avaliacao)"
            + " SELECT i.id, 'COMPRAR', i.titulo, i.centavos, COALESCE(i.descricao, ''), '',"
            + " CASE a.estado WHEN 'FEITO' THEN 'FAZER' WHEN 'PULADO' THEN 'NAO_FAZER'"
            + " ELSE 'ESPERAR' END,"
            + " COALESCE(a.respondidoEm, ?),"
            + " CASE WHEN a.estado IN ('FEITO', 'PULADO') THEN NULL"
            + " ELSE COALESCE(a.marcadoPara, i.dia || 'T' || COALESCE(i.hora, '19:00'), ?) END,"
            + " NULL, '', 0, NULL"
            + " FROM item i LEFT JOIN andamento a ON a.item = i.id AND a.dia = '"
            + SEM_REPETICAO
            + "' WHERE i.tipo = ?",
        new Object[] {agora, agora, DESEJO});
    var desejos = "(SELECT id FROM item WHERE tipo = '" + DESEJO + "')";
    banco.execSQL("DELETE FROM andamento WHERE item IN " + desejos);
    banco.execSQL("DELETE FROM etapa WHERE dono IN " + desejos);
    banco.execSQL("DELETE FROM plano WHERE item IN " + desejos);
    banco.execSQL("DELETE FROM item WHERE tipo = '" + DESEJO + "'");
    perguntarDeNovo(banco, agora);
  }

  /** Uma compra sem resposta passou a se encerrar sozinha: a conta começa agora, e não antes. */
  private static void perguntarDeNovo(SupportSQLiteDatabase banco, String agora) {
    banco.execSQL(
        "UPDATE decisao SET voltarEm = ? WHERE caminho = 'COMPRAR' AND escolha = 'ESPERAR'"
            + " AND voltarEm < ?",
        new Object[] {agora, agora});
  }

  /** Só a 2.0.0 tinha estas tabelas. Quem vem de antes passa por aqui com elas vazias. */
  static void criarEstoque(SupportSQLiteDatabase banco) {
    banco.execSQL(
        "CREATE TABLE IF NOT EXISTS dose (item TEXT NOT NULL, posicao INTEGER NOT NULL,"
            + " miligramas TEXT, unidades INTEGER NOT NULL, PRIMARY KEY(item, posicao))");
    banco.execSQL(
        "CREATE TABLE IF NOT EXISTS estoque (chave TEXT NOT NULL, nome TEXT, miligramas TEXT,"
            + " saldo INTEGER NOT NULL, contadoEm TEXT, PRIMARY KEY(chave))");
  }

  static void deixarOEstoque(SupportSQLiteDatabase banco, int diasDeSobra) {
    marcarOQueEstavaAcabando(banco, diasDeSobra);
    levarDoseParaADescricao(banco);
    banco.execSQL("DROP TABLE dose");
    banco.execSQL("DROP TABLE estoque");
  }

  /**
   * O aviso que já existia continua, agora como algo para comprar. A conta supõe uso todos os
   * dias: marcar um a mais é melhor do que perder um.
   */
  private static void marcarOQueEstavaAcabando(SupportSQLiteDatabase banco, int diasDeSobra) {
    var porDia = usoPorDia(banco);
    var faltam = new LinkedHashMap<String, String>();
    try (var linhas = banco.query("SELECT chave, nome, saldo FROM estoque ORDER BY rowid")) {
      while (linhas.moveToNext()) {
        int usa = porDia.getOrDefault(linhas.getString(0), 0);
        if (usa > 0 && linhas.getInt(2) <= usa * diasDeSobra)
          faltam.putIfAbsent(igual(linhas.getString(1)), linhas.getString(1));
      }
    }
    for (var nome : faltam.values())
      banco.execSQL(
          "INSERT OR IGNORE INTO remedio_em_falta (nome) VALUES (?)", new Object[] {nome});
  }

  /** Cada rotina tem os seus dias: vale a que mais usa, somada ao que não é de rotina. */
  private static Map<String, Integer> usoPorDia(SupportSQLiteDatabase banco) {
    var porRotina = new HashMap<String, Map<String, Integer>>();
    try (var linhas =
        banco.query(
            "SELECT i.titulo, d.miligramas, COALESCE(i.rotina, ''), d.unidades"
                + " FROM dose d JOIN item i ON i.id = d.item")) {
      while (linhas.moveToNext())
        porRotina
            .computeIfAbsent(
                igual(linhas.getString(0)) + "|" + linhas.getString(1), chave -> new HashMap<>())
            .merge(linhas.getString(2), linhas.getInt(3), Integer::sum);
    }
    var uso = new HashMap<String, Integer>();
    porRotina.forEach(
        (chave, rotinas) -> {
          var soltos = rotinas.remove("");
          int maior = rotinas.values().stream().mapToInt(Integer::intValue).max().orElse(0);
          uso.put(chave, maior + (soltos == null ? 0 : soltos));
        });
    return uso;
  }

  /** Como a 2.0.0 comparava os nomes. */
  private static String igual(String nome) {
    return nome.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }

  /** A dose que a pessoa escreveu não se perde: "2 x 75 mg + 1 x 37,5 mg". */
  private static void levarDoseParaADescricao(SupportSQLiteDatabase banco) {
    var doses = new LinkedHashMap<String, String>();
    try (var linhas =
        banco.query(
            "SELECT item, unidades || ' x ' || replace(miligramas, '.', ',') || ' mg' FROM dose"
                + " WHERE miligramas <> '0' ORDER BY item, posicao")) {
      while (linhas.moveToNext())
        doses.merge(linhas.getString(0), linhas.getString(1), (uma, outra) -> uma + " + " + outra);
    }
    doses.forEach(
        (item, dose) ->
            banco.execSQL(
                "UPDATE item SET descricao = CASE WHEN COALESCE(descricao, '') = '' THEN ?"
                    + " ELSE descricao || char(10) || ? END WHERE id = ?",
                new Object[] {dose, dose, item}));
  }

  /** O SQLite do Android 13 ainda não tira uma coluna: a tabela é refeita sem ela. */
  private static void tirarQuantidadeDoItem(SupportSQLiteDatabase banco) {
    var colunas =
        "id, tipo, titulo, dia, hora, depoisDe, recorrencia, rotina, madrugada, notificacaoAntes,"
            + " alarmeAntes, minutos, preparo, trajeto, nota, descricao, prazo, centavos,"
            + " prioridade, metodo, primeiraEm, ultimoDia";
    banco.execSQL(
        "CREATE TABLE item_novo (`id` TEXT NOT NULL, `tipo` TEXT, `titulo` TEXT, `dia` TEXT,"
            + " `hora` TEXT, `depoisDe` TEXT, `recorrencia` TEXT, `rotina` TEXT,"
            + " `madrugada` INTEGER NOT NULL DEFAULT 0, `notificacaoAntes` INTEGER NOT NULL,"
            + " `alarmeAntes` INTEGER NOT NULL, `minutos` INTEGER NOT NULL,"
            + " `preparo` INTEGER NOT NULL, `trajeto` INTEGER NOT NULL, `nota` TEXT,"
            + " `descricao` TEXT, `prazo` TEXT, `centavos` INTEGER NOT NULL, `prioridade` TEXT,"
            + " `metodo` TEXT, `primeiraEm` TEXT, `ultimoDia` TEXT, PRIMARY KEY(`id`))");
    banco.execSQL(
        "INSERT INTO item_novo (" + colunas + ") SELECT " + colunas + " FROM item ORDER BY rowid");
    banco.execSQL("DROP TABLE item");
    banco.execSQL("ALTER TABLE item_novo RENAME TO item");
  }

  /** Serve para o banco aberto e para um backup do formato 8 ou anterior. */
  static void ajustarParaA2(SupportSQLiteDatabase banco) {
    nomearAnoNovo(banco);
    darComecoAoLazer(banco);
    banco.execSQL("UPDATE item SET madrugada = 0 WHERE hora >= '13:00'");
  }

  /**
   * A hora do lazer era a de parar, e continua tocando igual. O começo ninguém tinha dito: fica
   * uma hora antes ou, se isso cairia no dia anterior, à meia-noite. Todo lazer sai com duração.
   */
  private static void darComecoAoLazer(SupportSQLiteDatabase banco) {
    banco.execSQL(
        "UPDATE andamento SET marcadoPara = strftime('%Y-%m-%dT%H:%M', marcadoPara, '-60 minutes')"
            + " WHERE estado = 'ABERTO' AND marcadoPara IS NOT NULL"
            + " AND item IN (SELECT id FROM item WHERE tipo = 'LAZER' AND minutos = 0)");
    var noComecoDoDia = "hora > '00:00' AND hora < '01:00' AND madrugada = 0";
    banco.execSQL(
        "UPDATE item SET"
            + " minutos = CASE WHEN " + noComecoDoDia
            + " THEN CAST(strftime('%M', hora) AS INTEGER) ELSE 60 END,"
            + " hora = CASE WHEN " + noComecoDoDia
            + " THEN '00:00' WHEN hora = '00:00' AND madrugada = 0 THEN hora"
            + " ELSE strftime('%H:%M', hora, '-60 minutes') END,"
            + " madrugada = CASE WHEN hora < '01:00' THEN 0 ELSE madrugada END"
            + " WHERE tipo = 'LAZER' AND hora IS NOT NULL AND minutos = 0");
  }

  /** O nome é um dado da pessoa, e não um texto da tela: por isso não está nos recursos. */
  private static void nomearAnoNovo(SupportSQLiteDatabase banco) {
    banco.execSQL("UPDATE feriado SET nome = 'Ano Novo' WHERE nome = '' AND dia LIKE '%-01-01'");
    banco.execSQL(
        "UPDATE registro SET titulo = 'Ano Novo'"
            + " WHERE tipo = 'FERIADO' AND titulo = '' AND doDia LIKE '%-01-01'");
  }

  /** Até a 1.9, a rotina decidia sozinha: antes das 4:00, menos Acordar, era o fim do dia. */
  static void marcarMadrugadas(SupportSQLiteDatabase banco) {
    banco.execSQL(
        "UPDATE item SET madrugada = 1"
            + " WHERE rotina IS NOT NULL AND hora < '04:00' AND tipo <> 'ACORDAR'");
  }

  private static final String SOLTO_DE_MADRUGADA =
      "SELECT id FROM item WHERE rotina IS NULL AND hora < '04:00' AND dia IS NOT NULL";
  private static final String SEM_REPETICAO = "1970-01-01";

  private Migracoes() {}

  /** O mesmo ajuste serve para o banco aberto e para um backup do formato 6 ou anterior. */
  static void corrigirDias(SupportSQLiteDatabase banco, LocalDate hoje) {
    avancarUmDia(banco, "andamento", "item", "dia");
    avancarUmDia(banco, "etapa", "dono", "grupo");
    banco.execSQL(
        "UPDATE item SET dia = date(dia, '+1 day') WHERE id IN (" + SOLTO_DE_MADRUGADA + ")");
    banco.execSQL(
        "UPDATE item SET notificacaoAntes = 1440 WHERE tipo IN ('CONTA', 'DATA_ESPECIAL')"
            + " AND notificacaoAntes = 0 AND alarmeAntes = 0");
    comecarNoDiaCerto(banco, hoje);
  }

  /**
   * O que se repete podia constar na véspera do dia em que foi criado. Passa a começar na primeira
   * resposta ou, sem nenhuma, agora. O que ainda vem nesta madrugada não se perde.
   */
  private static void comecarNoDiaCerto(SupportSQLiteDatabase banco, LocalDate hoje) {
    var inicio =
        "COALESCE((SELECT MIN(a.dia) FROM andamento a WHERE a.item = item.id),"
            + " CASE WHEN hora < '04:00' AND rotina IS NOT NULL THEN '"
            + hoje.minusDays(1)
            + "' ELSE '"
            + hoje
            + "' END)";
    banco.execSQL(
        "UPDATE item SET dia = "
            + inicio
            + " WHERE dia < "
            + inicio
            + " AND (rotina IS NOT NULL OR recorrencia LIKE 'DIARIA%'"
            + " OR recorrencia LIKE 'SEMANAL%')");
  }

  /** Em dois passos, porque o dia faz parte da chave e os dias vizinhos também mudam. */
  private static void avancarUmDia(
      SupportSQLiteDatabase banco, String tabela, String dono, String dia) {
    banco.execSQL(
        "UPDATE " + tabela + " SET " + dia + " = 'x' || date(" + dia + ", '+1 day') WHERE "
            + dia + " NOT IN ('', '" + SEM_REPETICAO + "') AND "
            + dono + " IN (" + SOLTO_DE_MADRUGADA + ")");
    banco.execSQL(
        "UPDATE " + tabela + " SET " + dia + " = substr(" + dia + ", 2) WHERE " + dia
            + " LIKE 'x%'");
  }
}

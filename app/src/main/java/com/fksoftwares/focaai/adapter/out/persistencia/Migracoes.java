package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import java.time.LocalDate;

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
          ajustarParaA2(banco);
        }
      };

  /** Serve para o banco aberto e para um backup do formato 8 ou anterior. */
  static void ajustarParaA2(SupportSQLiteDatabase banco) {
    nomearAnoNovo(banco);
    darComecoAoLazer(banco);
    banco.execSQL("UPDATE item SET madrugada = 0 WHERE hora >= '13:00'");
  }

  /**
   * A hora do lazer era a de parar, e continua tocando igual. O começo ninguém tinha dito: fica
   * uma hora antes ou, se isso cairia no dia anterior, à meia-noite.
   */
  private static void darComecoAoLazer(SupportSQLiteDatabase banco) {
    banco.execSQL(
        "UPDATE andamento SET marcadoPara = strftime('%Y-%m-%dT%H:%M', marcadoPara, '-60 minutes')"
            + " WHERE estado = 'ABERTO' AND marcadoPara IS NOT NULL"
            + " AND item IN (SELECT id FROM item WHERE tipo = 'LAZER' AND minutos = 0)");
    var noComecoDoDia = "hora < '01:00' AND madrugada = 0";
    banco.execSQL(
        "UPDATE item SET"
            + " minutos = CASE WHEN " + noComecoDoDia
            + " THEN CAST(strftime('%M', hora) AS INTEGER) ELSE 60 END,"
            + " hora = CASE WHEN " + noComecoDoDia
            + " THEN '00:00' ELSE strftime('%H:%M', hora, '-60 minutes') END,"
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

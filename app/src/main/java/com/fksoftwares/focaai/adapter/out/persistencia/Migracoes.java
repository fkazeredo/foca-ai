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

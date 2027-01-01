package com.fksoftwares.focaai.adapter.out.persistencia;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    version = 12,
    exportSchema = false,
    entities = {
      Tabelas.ItemLinha.class,
      Tabelas.PlanoDeDiasLinha.class,
      Tabelas.RemedioEmFaltaLinha.class,
      Tabelas.SobreposicaoLinha.class,
      Tabelas.AndamentoLinha.class,
      Tabelas.EtapaLinha.class,
      Tabelas.RotinaLinha.class,
      Tabelas.ExcecaoLinha.class,
      Tabelas.FeriadoLinha.class,
      Tabelas.SessaoLinha.class,
      Tabelas.DistracaoLinha.class,
      Tabelas.SaidaLinha.class,
      Tabelas.GastoLinha.class,
      Tabelas.RegistroLinha.class,
      Tabelas.PlanejadoLinha.class,
      Tabelas.FechamentoLinha.class,
      Tabelas.DecisaoLinha.class,
      Tabelas.RegraLinha.class,
      Tabelas.OcorrenciaLinha.class,
      Tabelas.DiarioLinha.class,
      Tabelas.ObservacaoLinha.class
    })
public abstract class Banco extends RoomDatabase {
  abstract ItemDao itens();

  abstract RemedioEmFaltaDao remediosEmFalta();

  abstract SobreposicaoDao sobreposicoes();

  abstract EtapaDao etapas();

  abstract RotinaDao rotinas();

  abstract FocoDao foco();

  abstract SaidaDao saidas();

  abstract HistoricoDao historico();

  abstract PlanejadoDao planejados();

  abstract DiarioDao diario();

  abstract DecisaoDao decisoes();

  abstract RegraDao regras();

  /** Até a 1.5, os dados só vêm pelo backup. Da 1.6 em diante, cada versão tem a sua migração. */
  public static Banco abrir(Context contexto) {
    return abrir(contexto, "foca-itens.db");
  }

  public static Banco abrir(Context contexto, String arquivo) {
    return Room.databaseBuilder(contexto, Banco.class, arquivo)
        .addMigrations(
            Migracoes.DE_5_PARA_6,
            Migracoes.DE_6_PARA_7,
            Migracoes.DE_7_PARA_8,
            Migracoes.de8Para9(diasDeSobra(contexto)),
            Migracoes.DE_9_PARA_10,
            Migracoes.DE_10_PARA_11,
            Migracoes.DE_11_PARA_12)
        .fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4)
        .build();
  }

  /** Uma preferência que só a 2.0.0 gravou. */
  private static int diasDeSobra(Context contexto) {
    return contexto
        .getSharedPreferences("preferencias", Context.MODE_PRIVATE)
        .getInt("estoqueDias", Migracoes.DIAS_DE_SOBRA);
  }

  public static Banco temporario(Context contexto) {
    return Room.inMemoryDatabaseBuilder(contexto, Banco.class).allowMainThreadQueries().build();
  }
}

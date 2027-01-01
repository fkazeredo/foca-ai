package com.fksoftwares.focaai.adapter.out.persistencia;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    version = 6,
    exportSchema = false,
    entities = {
      Tabelas.ItemLinha.class,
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
      Tabelas.DecisaoLinha.class,
      Tabelas.RegraLinha.class,
      Tabelas.OcorrenciaLinha.class,
      Tabelas.DiarioLinha.class,
      Tabelas.ObservacaoLinha.class
    })
public abstract class Banco extends RoomDatabase {
  abstract ItemDao itens();

  abstract EtapaDao etapas();

  abstract RotinaDao rotinas();

  abstract FocoDao foco();

  abstract SaidaDao saidas();

  abstract HistoricoDao historico();

  abstract DiarioDao diario();

  abstract DecisaoDao decisoes();

  abstract RegraDao regras();

  /** Até a 1.5, os dados só vêm pelo backup. Da 1.6 em diante, cada versão tem a sua migração. */
  public static Banco abrir(Context contexto) {
    return abrir(contexto, "foca-itens.db");
  }

  public static Banco abrir(Context contexto, String arquivo) {
    return Room.databaseBuilder(contexto, Banco.class, arquivo)
        .addMigrations(Migracoes.DE_5_PARA_6)
        .fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4)
        .build();
  }

  public static Banco temporario(Context contexto) {
    return Room.inMemoryDatabaseBuilder(contexto, Banco.class).allowMainThreadQueries().build();
  }
}

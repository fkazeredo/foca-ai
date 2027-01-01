package com.fksoftwares.focaai.adapter.out.persistencia;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    version = 5,
    exportSchema = false,
    entities = {
      Tabelas.ItemLinha.class,
      Tabelas.AndamentoLinha.class,
      Tabelas.EtapaLinha.class,
      Tabelas.RotinaLinha.class,
      Tabelas.ExcecaoLinha.class,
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

  /** Quem vem de uma versão anterior traz os dados pelo backup, que sabe se atualizar. */
  public static Banco abrir(Context contexto) {
    return Room.databaseBuilder(contexto, Banco.class, "foca-itens.db")
        .fallbackToDestructiveMigration(true)
        .build();
  }

  public static Banco temporario(Context contexto) {
    return Room.inMemoryDatabaseBuilder(contexto, Banco.class).allowMainThreadQueries().build();
  }
}

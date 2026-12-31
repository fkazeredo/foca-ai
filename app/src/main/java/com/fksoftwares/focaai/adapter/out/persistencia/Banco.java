package com.fksoftwares.focaai.adapter.out.persistencia;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    version = 1,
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

  /** O arquivo tem outro nome porque o modelo da 1.1 não tem equivalente direto neste. */
  public static Banco abrir(Context contexto) {
    return Room.databaseBuilder(contexto, Banco.class, "foca-itens.db").build();
  }

  public static Banco temporario(Context contexto) {
    return Room.inMemoryDatabaseBuilder(contexto, Banco.class).allowMainThreadQueries().build();
  }
}

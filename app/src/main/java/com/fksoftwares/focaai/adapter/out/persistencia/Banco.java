package com.fksoftwares.focaai.adapter.out.persistencia;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    version = 1,
    exportSchema = false,
    entities = {
      Tabelas.TarefaLinha.class,
      Tabelas.EtapaLinha.class,
      Tabelas.RotinaLinha.class,
      Tabelas.ExecucaoLinha.class,
      Tabelas.CompromissoLinha.class,
      Tabelas.CancelamentoLinha.class,
      Tabelas.AlarmeLinha.class,
      Tabelas.SessaoLinha.class,
      Tabelas.DistracaoLinha.class,
      Tabelas.SaidaLinha.class,
      Tabelas.GastoLinha.class,
      Tabelas.DesejoLinha.class,
      Tabelas.CompraLinha.class,
      Tabelas.RegistroLinha.class,
      Tabelas.DiarioLinha.class,
      Tabelas.ObservacaoLinha.class
    })
public abstract class Banco extends RoomDatabase {
  abstract TarefaDao tarefas();

  abstract EtapaDao etapas();

  abstract RotinaDao rotinas();

  abstract CompromissoDao compromissos();

  abstract AlarmeDao alarmes();

  abstract FocoDao foco();

  abstract SaidaDao saidas();

  abstract CompraDao compras();

  abstract HistoricoDao historico();

  abstract DiarioDao diario();

  public static Banco abrir(Context contexto) {
    return Room.databaseBuilder(contexto, Banco.class, "foca.db").build();
  }

  public static Banco temporario(Context contexto) {
    return Room.inMemoryDatabaseBuilder(contexto, Banco.class).allowMainThreadQueries().build();
  }
}

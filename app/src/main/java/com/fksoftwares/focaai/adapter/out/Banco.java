package com.fksoftwares.focaai.adapter.out;

import android.content.Context;
import androidx.room.*;
import com.fksoftwares.focaai.application.Caderno;
import com.fksoftwares.focaai.application.port.out.Repositorio;
import com.google.gson.Gson;

@Database(
    entities = {Banco.Linha.class},
    version = 1,
    exportSchema = false)
public abstract class Banco extends RoomDatabase implements Repositorio {
  @Entity
  public static class Linha {
    @PrimaryKey public int id = 1;
    public String corpo;
  }

  @Dao
  public interface Dados {
    @Query("SELECT corpo FROM Linha WHERE id=1")
    String obter();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void gravar(Linha linha);
  }

  public abstract Dados dados();

  private final Gson gson = new Gson();

  @Override
  public Caderno ler() {
    var texto = dados().obter();
    return texto == null ? new Caderno() : gson.fromJson(texto, Caderno.class);
  }

  @Override
  public void salvar(Caderno c) {
    var l = new Linha();
    l.corpo = gson.toJson(c);
    dados().gravar(l);
  }

  public static Banco abrir(Context ctx) {
    return Room.databaseBuilder(ctx, Banco.class, "agenda.db").build();
  }
}

package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface AlarmeDao {
  @Query("SELECT * FROM alarme ORDER BY hora")
  List<Tabelas.AlarmeLinha> todos();

  @Query("SELECT * FROM alarme WHERE id = :id")
  Tabelas.AlarmeLinha buscar(String id);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.AlarmeLinha linha);

  @Query("DELETE FROM alarme WHERE id = :id")
  void excluir(String id);
}

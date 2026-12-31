package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface TarefaDao {
  @Query("SELECT * FROM tarefa ORDER BY rowid")
  List<Tabelas.TarefaLinha> todas();

  @Query("SELECT * FROM tarefa WHERE id = :id")
  Tabelas.TarefaLinha buscar(String id);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.TarefaLinha linha);

  @Query("DELETE FROM tarefa WHERE id = :id")
  void excluir(String id);
}

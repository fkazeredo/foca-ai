package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface RemedioEmFaltaDao {
  @Query("SELECT nome FROM remedio_em_falta ORDER BY rowid")
  List<String> todos();

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  void gravar(Tabelas.RemedioEmFaltaLinha linha);

  @Query("DELETE FROM remedio_em_falta WHERE nome = :nome")
  void excluir(String nome);
}

package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface EstoqueDao {
  @Query("SELECT * FROM estoque ORDER BY rowid")
  List<Tabelas.EstoqueLinha> todos();

  @Query("SELECT * FROM estoque WHERE chave = :chave")
  Tabelas.EstoqueLinha buscar(String chave);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.EstoqueLinha linha);

  @Query("DELETE FROM estoque WHERE chave = :chave")
  void excluir(String chave);

  @Query("SELECT * FROM dose ORDER BY posicao")
  List<Tabelas.DoseLinha> doses();

  @Query("SELECT * FROM dose WHERE item = :item ORDER BY posicao")
  List<Tabelas.DoseLinha> doses(String item);

  @Insert
  void gravar(List<Tabelas.DoseLinha> linhas);

  @Query("DELETE FROM dose WHERE item = :item")
  void excluirDoses(String item);
}

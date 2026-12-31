package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface DecisaoDao {
  @Query("SELECT * FROM decisao")
  List<Tabelas.DecisaoLinha> todas();

  @Query("SELECT * FROM decisao WHERE id = :id")
  Tabelas.DecisaoLinha buscar(String id);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.DecisaoLinha linha);

  @Query("DELETE FROM decisao WHERE id = :id")
  void excluir(String id);

  @Query("SELECT * FROM regra")
  List<Tabelas.RegraLinha> regras();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.RegraLinha linha);

  @Query("DELETE FROM regra WHERE id = :id")
  void excluirRegra(String id);
}

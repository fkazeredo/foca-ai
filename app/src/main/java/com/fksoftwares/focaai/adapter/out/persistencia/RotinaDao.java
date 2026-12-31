package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface RotinaDao {
  @Query("SELECT * FROM rotina ORDER BY rowid")
  List<Tabelas.RotinaLinha> todas();

  @Query("SELECT * FROM rotina WHERE id = :id")
  Tabelas.RotinaLinha buscar(String id);

  @Query("SELECT * FROM execucao WHERE rotina = :rotina")
  List<Tabelas.ExecucaoLinha> execucoes(String rotina);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.RotinaLinha linha);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(List<Tabelas.ExecucaoLinha> linhas);

  @Query("DELETE FROM rotina WHERE id = :id")
  void excluir(String id);

  @Query("DELETE FROM execucao WHERE rotina = :rotina")
  void excluirExecucoes(String rotina);
}

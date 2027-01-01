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

  @Query("SELECT * FROM excecao WHERE rotina = :rotina")
  List<Tabelas.ExcecaoLinha> excecoes(String rotina);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.RotinaLinha linha);

  @Insert
  void gravar(List<Tabelas.ExcecaoLinha> linhas);

  @Query("SELECT * FROM feriado ORDER BY dia")
  List<Tabelas.FeriadoLinha> feriados();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.FeriadoLinha linha);

  @Query("DELETE FROM feriado WHERE dia = :dia")
  void excluirFeriado(String dia);

  @Query("DELETE FROM rotina WHERE id = :id")
  void excluir(String id);

  @Query("DELETE FROM excecao WHERE rotina = :rotina")
  void excluirExcecoes(String rotina);
}

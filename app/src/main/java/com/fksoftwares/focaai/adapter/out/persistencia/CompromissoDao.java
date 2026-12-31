package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface CompromissoDao {
  @Query("SELECT * FROM compromisso ORDER BY rowid")
  List<Tabelas.CompromissoLinha> todos();

  @Query("SELECT * FROM compromisso WHERE id = :id")
  Tabelas.CompromissoLinha buscar(String id);

  @Query("SELECT dia FROM cancelamento WHERE compromisso = :compromisso")
  List<String> cancelamentos(String compromisso);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.CompromissoLinha linha);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(List<Tabelas.CancelamentoLinha> linhas);

  @Query("DELETE FROM compromisso WHERE id = :id")
  void excluir(String id);

  @Query("DELETE FROM cancelamento WHERE compromisso = :compromisso")
  void excluirCancelamentos(String compromisso);
}

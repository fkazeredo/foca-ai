package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface FocoDao {
  @Query("SELECT * FROM sessao WHERE id = 1")
  Tabelas.SessaoLinha sessao();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.SessaoLinha linha);

  @Query("DELETE FROM sessao")
  void limparSessao();

  @Query("SELECT * FROM distracao ORDER BY anotadaEm")
  List<Tabelas.DistracaoLinha> distracoes();

  @Query("SELECT * FROM distracao WHERE id = :id")
  Tabelas.DistracaoLinha distracao(String id);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.DistracaoLinha linha);
}

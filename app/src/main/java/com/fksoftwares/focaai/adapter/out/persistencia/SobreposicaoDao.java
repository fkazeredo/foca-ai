package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface SobreposicaoDao {
  @Query("SELECT * FROM sobreposicao")
  List<Tabelas.SobreposicaoLinha> todas();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.SobreposicaoLinha linha);

  @Query("DELETE FROM sobreposicao WHERE chave = :chave")
  void excluir(String chave);
}

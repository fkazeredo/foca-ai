package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface SobreposicaoDao {
  @Query("SELECT chave FROM sobreposicao")
  List<String> todas();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.SobreposicaoLinha linha);
}

package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface DiarioDao {
  @Query("SELECT * FROM diario ORDER BY dia DESC")
  List<Tabelas.DiarioLinha> dias();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.DiarioLinha linha);

  @Query("SELECT * FROM observacao ORDER BY dia DESC")
  List<Tabelas.ObservacaoLinha> observacoes();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.ObservacaoLinha linha);

  @Query("DELETE FROM observacao WHERE id = :id")
  void excluirObservacao(String id);
}

package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import java.util.List;

@Dao
abstract class RegraDao {
  @Query("SELECT * FROM regra")
  abstract List<Tabelas.RegraLinha> todas();

  @Insert
  abstract void gravar(List<Tabelas.RegraLinha> linhas);

  @Query("DELETE FROM regra WHERE id = :id")
  abstract void excluir(String id);

  @Transaction
  void trocar(String id, List<Tabelas.RegraLinha> linhas) {
    excluir(id);
    gravar(linhas);
  }

  @Query("SELECT * FROM ocorrencia WHERE quando >= :inicio")
  abstract List<Tabelas.OcorrenciaLinha> ocorrenciasDesde(String inicio);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  abstract void registrar(Tabelas.OcorrenciaLinha linha);
}

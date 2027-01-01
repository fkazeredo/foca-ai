package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface PlanejadoDao {
  @Query("SELECT * FROM planejado WHERE dia BETWEEN :inicio AND :fim ORDER BY dia, previsto")
  List<Tabelas.PlanejadoLinha> entre(String inicio, String fim);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(List<Tabelas.PlanejadoLinha> linhas);

  @Query("SELECT * FROM fechamento WHERE id = 1")
  Tabelas.FechamentoLinha fechamento();

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.FechamentoLinha linha);
}

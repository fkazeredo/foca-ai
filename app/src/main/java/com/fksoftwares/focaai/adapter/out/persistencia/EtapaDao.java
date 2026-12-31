package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
interface EtapaDao {
  @Query("SELECT * FROM etapa ORDER BY dono, grupo, posicao")
  List<Tabelas.EtapaLinha> todas();

  @Query("SELECT * FROM etapa WHERE dono = :dono ORDER BY grupo, posicao")
  List<Tabelas.EtapaLinha> de(String dono);

  @Insert
  void gravar(List<Tabelas.EtapaLinha> linhas);

  @Query("DELETE FROM etapa WHERE dono = :dono")
  void excluirDe(String dono);
}

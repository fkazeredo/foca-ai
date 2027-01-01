package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
interface HistoricoDao {
  @Query("SELECT * FROM registro WHERE dia BETWEEN :inicio AND :fim")
  List<Tabelas.RegistroLinha> entre(String inicio, String fim);

  @Query("SELECT * FROM registro WHERE dia >= :inicio")
  List<Tabelas.RegistroLinha> desde(String inicio);

  @Query("SELECT * FROM registro WHERE referencia = :item")
  List<Tabelas.RegistroLinha> sobre(String item);

  @Insert
  void gravar(Tabelas.RegistroLinha linha);

  @Query("DELETE FROM registro WHERE id = :id")
  void excluir(String id);
}

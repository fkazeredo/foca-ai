package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface SaidaDao {
  @Query("SELECT * FROM saida WHERE id = :id")
  Tabelas.SaidaLinha buscar(int id);

  @Query("SELECT * FROM gasto WHERE saida = :saida ORDER BY posicao")
  List<Tabelas.GastoLinha> gastos(int saida);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.SaidaLinha linha);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(List<Tabelas.GastoLinha> linhas);

  @Query("DELETE FROM saida WHERE id = :id")
  void excluir(int id);

  @Query("DELETE FROM gasto WHERE saida = :saida")
  void excluirGastos(int saida);
}

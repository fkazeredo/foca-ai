package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface CompraDao {
  @Query("SELECT * FROM compra ORDER BY rowid")
  List<Tabelas.CompraLinha> itens();

  @Query("SELECT * FROM compra WHERE id = :id")
  Tabelas.CompraLinha item(String id);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.CompraLinha linha);

  @Query("DELETE FROM compra WHERE id = :id")
  void excluirItem(String id);

  @Query("SELECT * FROM desejo ORDER BY reverEm")
  List<Tabelas.DesejoLinha> desejos();

  @Query("SELECT * FROM desejo WHERE id = :id")
  Tabelas.DesejoLinha desejo(String id);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.DesejoLinha linha);
}

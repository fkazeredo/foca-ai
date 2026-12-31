package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
interface ItemDao {
  @Query("SELECT * FROM item ORDER BY rowid")
  List<Tabelas.ItemLinha> todos();

  @Query("SELECT * FROM item WHERE id = :id")
  Tabelas.ItemLinha buscar(String id);

  @Query("SELECT * FROM andamento")
  List<Tabelas.AndamentoLinha> andamentos();

  @Query("SELECT * FROM andamento WHERE item = :item")
  List<Tabelas.AndamentoLinha> andamentos(String item);

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void gravar(Tabelas.ItemLinha linha);

  @Insert
  void gravar(List<Tabelas.AndamentoLinha> linhas);

  @Query("DELETE FROM item WHERE id = :id")
  void excluir(String id);

  @Query("DELETE FROM andamento WHERE item = :item")
  void excluirAndamentos(String item);
}

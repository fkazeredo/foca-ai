package com.fksoftwares.focaai.adapter.out.persistencia;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;

/** Copia todas as tabelas para um texto e as recoloca no lugar. */
public final class RetratoDoBanco {
  private static final int FORMATO = 1;
  private static final List<String> TABELAS =
      List.of(
          "tarefa",
          "etapa",
          "rotina",
          "execucao",
          "compromisso",
          "cancelamento",
          "alarme",
          "distracao",
          "saida",
          "gasto",
          "desejo",
          "compra",
          "registro",
          "diario",
          "observacao");
  private final Banco banco;

  public RetratoDoBanco(Banco banco) {
    this.banco = banco;
  }

  public String tirar() {
    var tabelas = new JsonObject();
    for (var tabela : TABELAS) tabelas.add(tabela, linhas(tabela));
    var retrato = new JsonObject();
    retrato.addProperty("formato", FORMATO);
    retrato.add("tabelas", tabelas);
    return retrato.toString();
  }

  /** Troca o conteúdo em uma transação: qualquer erro devolve o banco ao estado anterior. */
  public void recolocar(String json) {
    var retrato = JsonParser.parseString(json).getAsJsonObject();
    if (retrato.get("formato").getAsInt() != FORMATO)
      throw new IllegalArgumentException("Formato de cópia desconhecido");
    var tabelas = retrato.getAsJsonObject("tabelas");
    banco.runInTransaction(
        () -> {
          var escrita = banco.getOpenHelper().getWritableDatabase();
          escrita.delete("sessao", null, null);
          for (var tabela : TABELAS) {
            escrita.delete(tabela, null, null);
            for (var linha : tabelas.getAsJsonArray(tabela))
              escrita.insert(
                  tabela, SQLiteDatabase.CONFLICT_ABORT, valores(linha.getAsJsonObject()));
          }
        });
  }

  private JsonArray linhas(String tabela) {
    var linhas = new JsonArray();
    try (var cursor = banco.getOpenHelper().getReadableDatabase().query("SELECT * FROM " + tabela)) {
      while (cursor.moveToNext()) {
        var linha = new JsonObject();
        for (int i = 0; i < cursor.getColumnCount(); i++)
          if (cursor.getType(i) == Cursor.FIELD_TYPE_INTEGER)
            linha.addProperty(cursor.getColumnName(i), cursor.getLong(i));
          else linha.addProperty(cursor.getColumnName(i), cursor.getString(i));
        linhas.add(linha);
      }
    }
    return linhas;
  }

  private ContentValues valores(JsonObject linha) {
    var valores = new ContentValues();
    for (var coluna : linha.entrySet()) colocar(valores, coluna.getKey(), coluna.getValue());
    return valores;
  }

  private void colocar(ContentValues valores, String coluna, JsonElement valor) {
    if (valor.isJsonNull()) valores.putNull(coluna);
    else if (valor.getAsJsonPrimitive().isNumber()) valores.put(coluna, valor.getAsLong());
    else valores.put(coluna, valor.getAsString());
  }
}

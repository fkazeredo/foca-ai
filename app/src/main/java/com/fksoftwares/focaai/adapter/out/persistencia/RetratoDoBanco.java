package com.fksoftwares.focaai.adapter.out.persistencia;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.regra.Atitude;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Copia todas as tabelas para um texto e as recoloca no lugar. */
public final class RetratoDoBanco {
  private static final int FORMATO = 13;

  /** O da versão 1.2, o mais antigo que ainda pode ser restaurado. */
  private static final int FORMATO_MAIS_ANTIGO = 2;

  private static final List<String> TABELAS =
      List.of(
          "item",
          "plano",
          "remedio_em_falta",
          "sobreposicao",
          "andamento",
          "etapa",
          "rotina",
          "excecao",
          "feriado",
          "distracao",
          "saida",
          "gasto",
          "registro",
          "planejado",
          "fechamento",
          "decisao",
          "regra",
          "ocorrencia",
          "diario",
          "observacao");
  private static final Map<String, Prioridade> PRIORIDADES_ANTERIORES =
      Map.of("ESSENCIAL", Prioridade.ALTA, "OPCIONAL", Prioridade.BAIXA);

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
    int formato = retrato.get("formato").getAsInt();
    if (formato < FORMATO_MAIS_ANTIGO || formato > FORMATO)
      throw new IllegalArgumentException("Formato de backup desconhecido");
    var tabelas = retrato.getAsJsonObject("tabelas");
    if (formato < FORMATO) atualizar(tabelas, formato);
    banco.runInTransaction(
        () -> {
          var escrita = banco.getOpenHelper().getWritableDatabase();
          escrita.delete("sessao", null, null);
          for (var tabela : TABELAS) {
            escrita.delete(tabela, null, null);
            inserir(escrita, tabelas, tabela);
          }
          if (formato < 7) Migracoes.corrigirDias(escrita, LocalDate.now());
          if (formato < 8) Migracoes.marcarMadrugadas(escrita);
          if (formato < 9) Migracoes.ajustarParaA2(escrita);
          if (formato == 9) {
            Migracoes.criarEstoque(escrita);
            for (var antiga : List.of("dose", "estoque")) inserir(escrita, tabelas, antiga);
            Migracoes.deixarOEstoque(escrita, Migracoes.DIAS_DE_SOBRA);
          }
          if (formato < 13) Migracoes.levarDesejos(escrita, LocalDateTime.now());
        });
  }

  private void inserir(SupportSQLiteDatabase escrita, JsonObject tabelas, String tabela) {
    for (var linha : tabelas.getAsJsonArray(tabela))
      escrita.insert(tabela, SQLiteDatabase.CONFLICT_ABORT, valores(linha.getAsJsonObject()));
  }

  private void atualizar(JsonObject tabelas, int formato) {
    if (formato >= 11) return;
    tabelas.add("plano", new JsonArray());
    if (formato == 10) return;
    tabelas.add("remedio_em_falta", new JsonArray());
    for (var item : tabelas.getAsJsonArray("item")) item.getAsJsonObject().remove("quantidade");
    if (formato == 9) return;
    tabelas.add("sobreposicao", new JsonArray());
    if (formato == 8) return;
    for (var nova : List.of("planejado", "fechamento")) tabelas.add(nova, new JsonArray());
    if (formato == 7) return;
    tabelas.add("feriado", new JsonArray());
    if (formato == 6) return;
    if (formato < 5) trazerDaVersao14(tabelas, formato);
    tabelas.add("regra", converterRegras(tabelas.getAsJsonArray("regra")));
    tabelas.add("ocorrencia", new JsonArray());
  }

  /** A regra só falava de compra. A primeira toma o lugar da que já vem com o app. */
  private JsonArray converterRegras(JsonArray antigas) {
    var novas = new JsonArray();
    for (var antiga : antigas) {
      var linha = antiga.getAsJsonObject();
      int dias = linha.remove("dias").getAsInt();
      if (novas.isEmpty())
        linha.addProperty("id", Regra.idDeFabrica(Momento.COMPRAR).valor());
      linha.addProperty("futura", 0);
      linha.addProperty("momento", Momento.COMPRAR.name());
      linha.addProperty("vez", 1);
      linha.addProperty("atitude", Atitude.ESPERAR.name());
      linha.addProperty("espera", dias * 24 * 60);
      linha.addProperty("outraCoisa", "");
      linha.addProperty("excecoes", 0);
      linha.addProperty("ligada", 1);
      novas.add(linha);
    }
    return novas;
  }

  private void trazerDaVersao14(JsonObject tabelas, int formato) {
    for (var item : tabelas.getAsJsonArray("item")) atualizarItem(item.getAsJsonObject(), formato);
    for (var andamento : tabelas.getAsJsonArray("andamento"))
      andamento.getAsJsonObject().addProperty("combinado", 0);
    for (var dia : tabelas.getAsJsonArray("diario")) dia.getAsJsonObject().remove("descricao");
    for (var nova : List.of("decisao", "regra")) tabelas.add(nova, new JsonArray());
  }

  private void atualizarItem(JsonObject item, int formato) {
    if (formato < 3) separarDaRotina(item);
    if (formato < 4) {
      trocarModoPorAntecedencia(item);
      incluirDescricao(item);
    }
  }

  /** Dormir e lazer já tinham um aviso antes, no lugar do tempo para se arrumar. */
  private void trocarModoPorAntecedencia(JsonObject item) {
    item.remove("aviso");
    item.addProperty("notificacaoAntes", 0);
    item.addProperty("alarmeAntes", 0);
    if (item.get("tipo").getAsString().equals(Migracoes.DESEJO)) return;
    var tipo = TipoDeItem.valueOf(item.get("tipo").getAsString());
    var inicial = tipo.antecedenciaInicial(Antecedencia.padrao());
    item.addProperty("notificacaoAntes", inicial.notificacao());
    item.addProperty("alarmeAntes", inicial.alarme());
    int preparo = item.get("preparo").getAsInt();
    if (tipo == TipoDeItem.COMPROMISSO || preparo == 0) return;
    item.addProperty("notificacaoAntes", preparo);
    item.addProperty("preparo", 0);
  }

  /** Em uma ideia, a nota já era a descrição. */
  private void incluirDescricao(JsonObject item) {
    boolean ideia = item.get("tipo").getAsString().equals(TipoDeItem.IDEIA.name());
    item.addProperty("descricao", ideia ? item.get("nota").getAsString() : "");
    if (ideia) item.addProperty("nota", "");
  }

  /** O que valia só uma vez em uma rotina passa a ser um item solto. */
  private void separarDaRotina(JsonObject item) {
    if (item.remove("todaVez").getAsInt() == 0) item.add("rotina", JsonNull.INSTANCE);
    item.remove("naoPodeFaltar");
    item.add("nota", item.remove("levar"));
    var prioridade = item.get("prioridade").getAsString();
    item.addProperty(
        "prioridade", PRIORIDADES_ANTERIORES.getOrDefault(prioridade, Prioridade.NORMAL).name());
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

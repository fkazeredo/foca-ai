package com.fksoftwares.focaai.adapter.out;

import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.provider.CalendarContract.Instances;
import com.fksoftwares.focaai.application.Caderno;
import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public final class Arquivos {
  public static List<String> agenda(Context ctx, LocalDate d) {
    List<String> lista = new ArrayList<>();
    var z = ZoneId.systemDefault();
    try (var r =
        Instances.query(
            ctx.getContentResolver(),
            new String[] {Instances.BEGIN, Instances.END},
            d.atStartOfDay(z).toInstant().toEpochMilli(),
            d.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli())) {
      while (r != null && r.moveToNext())
        lista.add(hora(r.getLong(0)) + " – " + hora(r.getLong(1)) + "   Ocupado");
    } catch (SecurityException ignored) {
    }
    return lista;
  }

  private static String hora(long ms) {
    return Instant.ofEpochMilli(ms)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .withSecond(0)
        .withNano(0)
        .toString();
  }

  public static void exportar(Context ctx, Uri uri, String texto, boolean pdf) throws IOException {
    try (var out = ctx.getContentResolver().openOutputStream(uri, "wt")) {
      if (out == null) throw new IOException();
      if (!pdf) {
        out.write(texto.getBytes(StandardCharsets.UTF_8));
        return;
      }
      var doc = new PdfDocument();
      try {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(13);
        PdfDocument.Page page = null;
        int y = 800, num = 0;
        for (String linha : texto.split("\n")) {
          do {
            if (y > 780) {
              if (page != null) doc.finishPage(page);
              page = doc.startPage(new PdfDocument.PageInfo.Builder(595, 842, ++num).create());
              y = 45;
            }
            int n = p.breakText(linha, true, 500, null);
            page.getCanvas().drawText(linha.substring(0, n), 40, y, p);
            y += 21;
            linha = linha.substring(n);
          } while (!linha.isEmpty());
        }
        if (page != null) doc.finishPage(page);
        doc.writeTo(out);
      } finally {
        doc.close();
      }
    }
  }

  private static Cipher cifra(String senha, byte[] salt, byte[] iv, int modo) throws Exception {
    if (senha.length() < 10) throw new IllegalArgumentException();
    var spec = new PBEKeySpec(senha.toCharArray(), salt, 600000, 256);
    var key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec);
    Cipher g = Cipher.getInstance("AES/GCM/NoPadding");
    g.init(modo, new SecretKeySpec(key.getEncoded(), "AES"), new GCMParameterSpec(128, iv));
    return g;
  }

  public static void copiar(Context ctx, Uri uri, String senha, String json) throws Exception {
    var rnd = new SecureRandom();
    byte[] salt = new byte[16], iv = new byte[12];
    rnd.nextBytes(salt);
    rnd.nextBytes(iv);
    byte[] dados =
        cifra(senha, salt, iv, Cipher.ENCRYPT_MODE).doFinal(json.getBytes(StandardCharsets.UTF_8));
    try (var out = new DataOutputStream(ctx.getContentResolver().openOutputStream(uri, "wt"))) {
      out.writeInt(1);
      out.write(salt);
      out.write(iv);
      out.writeInt(dados.length);
      out.write(dados);
    }
  }

  public static Caderno restaurar(Context ctx, Uri uri, String senha) throws Exception {
    try (var in = new DataInputStream(ctx.getContentResolver().openInputStream(uri))) {
      if (in.readInt() != 1) throw new IOException();
      byte[] salt = new byte[16], iv = new byte[12];
      in.readFully(salt);
      in.readFully(iv);
      int tamanho = in.readInt();
      if (tamanho < 16 || tamanho > 16000000) throw new IOException();
      byte[] dados = new byte[tamanho];
      in.readFully(dados);
      var json =
          new String(
              cifra(senha, salt, iv, Cipher.DECRYPT_MODE).doFinal(dados), StandardCharsets.UTF_8);
      var c = new Gson().fromJson(json, Caderno.class);
      c.agenda().todos();
      c.registros();
      return c;
    }
  }
}

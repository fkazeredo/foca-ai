package com.fksoftwares.focaai.adapter.out.arquivo;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import com.fksoftwares.focaai.domain.relatorio.Documento;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Desenha o relatório em A4. Cada número aparece escrito: as barras só ajudam a comparar. */
final class RelatorioPdf {
  private static final int LARGURA = 595;
  private static final int ALTURA = 842;
  private static final int MARGEM = 48;
  private static final int UTIL = LARGURA - 2 * MARGEM;
  private static final int RODAPE = 36;
  private static final int ALTURA_DO_GRAFICO = 96;
  private static final int LARGURA_DO_VALOR = 150;

  private static final int ESCURO = Color.rgb(27, 54, 93);
  private static final int CLARO = Color.rgb(200, 212, 228);
  private static final int TEXTO = Color.rgb(30, 30, 30);
  private static final int APOIO = Color.rgb(95, 95, 95);

  private final PdfDocument arquivo = new PdfDocument();
  private final Documento documento;
  private PdfDocument.Page pagina;
  private int numero;
  private float y;

  RelatorioPdf(Documento documento) {
    this.documento = documento;
  }

  void escrever(OutputStream destino) throws IOException {
    try {
      novaPagina();
      texto(documento.titulo(), 22, true, ESCURO);
      texto(documento.periodo(), 12, false, APOIO);
      y += 8;
      for (var parte : documento.partes()) parte(parte);
      fecharPagina();
      arquivo.writeTo(destino);
    } finally {
      arquivo.close();
    }
  }

  private void parte(Documento.Parte parte) {
    reservar(parte.barras().isEmpty() ? 72 : 72 + ALTURA_DO_GRAFICO);
    y += 14;
    texto(parte.titulo(), 14, true, ESCURO);
    if (!parte.apoio().isEmpty()) texto(parte.apoio(), 9, false, APOIO);
    y += 2;
    if (!parte.barras().isEmpty()) grafico(parte.barras());
    for (var linha : parte.linhas()) linha(linha);
  }

  private void linha(Documento.Linha linha) {
    var nome = tinta(11, false, TEXTO);
    var valor = tinta(11, true, TEXTO);
    valor.setTextAlign(Paint.Align.RIGHT);
    var nomes = quebrar(nome, linha.nome(), UTIL - LARGURA_DO_VALOR);
    reservar(nomes.size() * 15 + 24);
    y += 15;
    tela().drawText(linha.valor(), LARGURA - MARGEM, y, valor);
    for (int i = 0; i < nomes.size(); i++) {
      if (i > 0) y += 15;
      tela().drawText(nomes.get(i), MARGEM, y, nome);
    }
    if (linha.porcento() != Documento.Linha.SEM_BARRA) {
      y += 6;
      float fim = MARGEM + UTIL * Math.min(100, linha.porcento()) / 100f;
      tela().drawRect(MARGEM, y, LARGURA - MARGEM, y + 5, tinta(0, false, CLARO));
      tela().drawRect(MARGEM, y, fim, y + 5, tinta(0, false, ESCURO));
      y += 7;
    }
    if (!linha.detalhe().isEmpty()) texto(linha.detalhe(), 9, false, APOIO);
    y += 3;
  }

  private void grafico(List<Documento.Barra> barras) {
    int maior = 1;
    for (var barra : barras) maior = Math.max(maior, barra.contagem().planejados());
    float passo = (float) UTIL / barras.size();
    float largura = Math.min(34, passo * 0.6f);
    float base = y + 14 + ALTURA_DO_GRAFICO;
    var rotulo = tinta(9, false, APOIO);
    rotulo.setTextAlign(Paint.Align.CENTER);
    for (int i = 0; i < barras.size(); i++) {
      var contagem = barras.get(i).contagem();
      float centro = MARGEM + passo * (i + 0.5f);
      float planejado = ALTURA_DO_GRAFICO * (float) contagem.planejados() / maior;
      float feito = ALTURA_DO_GRAFICO * (float) contagem.feitos() / maior;
      float esquerda = centro - largura / 2;
      tela().drawRect(
          esquerda, base - planejado, esquerda + largura, base, tinta(0, false, CLARO));
      tela().drawRect(
          esquerda, base - feito, esquerda + largura, base, tinta(0, false, ESCURO));
      if (!contagem.semDados())
        tela().drawText(
            contagem.feitos() + "/" + contagem.planejados(), centro, base - planejado - 4, rotulo);
      tela().drawText(barras.get(i).rotulo(), centro, base + 12, rotulo);
    }
    y = base + 18;
  }

  private void texto(String conteudo, int tamanho, boolean forte, int cor) {
    var tinta = tinta(tamanho, forte, cor);
    for (var linha : quebrar(tinta, conteudo, UTIL)) {
      reservar(tamanho + 6);
      y += tamanho + 4;
      tela().drawText(linha, MARGEM, y, tinta);
    }
  }

  private static List<String> quebrar(Paint tinta, String conteudo, float largura) {
    var linhas = new ArrayList<String>();
    for (var paragrafo : conteudo.split("\n")) {
      var resto = paragrafo;
      do {
        int cabem = tinta.breakText(resto, true, largura, null);
        int espaco = cabem < resto.length() ? resto.lastIndexOf(' ', cabem) : -1;
        int corte = espaco > 0 ? espaco + 1 : cabem;
        linhas.add(resto.substring(0, corte).trim());
        resto = resto.substring(corte);
      } while (!resto.isEmpty());
    }
    return linhas;
  }

  private static Paint tinta(int tamanho, boolean forte, int cor) {
    var tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    tinta.setColor(cor);
    if (tamanho > 0) tinta.setTextSize(tamanho);
    if (forte) tinta.setTypeface(Typeface.DEFAULT_BOLD);
    return tinta;
  }

  private Canvas tela() {
    return pagina.getCanvas();
  }

  private void reservar(float altura) {
    if (y + altura <= ALTURA - MARGEM - RODAPE) return;
    fecharPagina();
    novaPagina();
  }

  private void novaPagina() {
    pagina =
        arquivo.startPage(new PdfDocument.PageInfo.Builder(LARGURA, ALTURA, ++numero).create());
    y = MARGEM;
  }

  private void fecharPagina() {
    var tinta = tinta(8, false, APOIO);
    tela().drawText(documento.rodape(), MARGEM, ALTURA - MARGEM, tinta);
    tinta.setTextAlign(Paint.Align.RIGHT);
    tela().drawText("" + numero, LARGURA - MARGEM, ALTURA - MARGEM, tinta);
    arquivo.finishPage(pagina);
  }
}

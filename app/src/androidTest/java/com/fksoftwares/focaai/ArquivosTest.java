package com.fksoftwares.focaai;

import static org.junit.Assert.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import androidx.test.core.app.ApplicationProvider;
import com.fksoftwares.focaai.adapter.out.arquivo.ArquivoAndroidAdapter;
import com.fksoftwares.focaai.adapter.out.persistencia.*;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.*;
import java.io.File;
import java.nio.file.Files;
import org.junit.After;
import org.junit.Test;

public class ArquivosTest {
  private final Context contexto = ApplicationProvider.getApplicationContext();
  private final Banco banco = Banco.temporario(contexto);
  private final ItemRoomAdapter itens = new ItemRoomAdapter(banco);
  private final ArquivoAndroidAdapter arquivos =
      new ArquivoAndroidAdapter(contexto.getContentResolver(), new RetratoDoBanco(banco));
  private final File arquivo = new File(contexto.getCacheDir(), "teste");
  private final String destino = Uri.fromFile(arquivo).toString();

  @After
  public void limpar() {
    arquivo.delete();
    banco.close();
  }

  @Test
  public void aCopiaSoAbreComASenhaCertaENaoMostraOConteudo() throws Exception {
    var lista = Item.novo(PlanoDeItem.de(TipoDeItem.LISTA, new Titulo("Cordas novas")));
    itens.salvar(lista);
    arquivos.criarCopia(destino, "senha-de-teste".toCharArray());
    itens.excluir(lista.id());

    assertFalse(new String(Files.readAllBytes(arquivo.toPath())).contains("Cordas"));
    assertThrows(
        RegraVioladaException.class,
        () -> arquivos.restaurarCopia(destino, "outra-senha-aqui".toCharArray()));
    assertTrue(itens.todos().isEmpty());

    arquivos.restaurarCopia(destino, "senha-de-teste".toCharArray());
    assertEquals("Cordas novas", itens.todos().get(0).titulo());
  }

  @Test
  public void umLugarQueNaoGuardaOArquivoNaoContaComoBackup() {
    assertThrows(
        RegraVioladaException.class,
        () -> arquivos.criarCopia("file:///dev/null", "senha-de-teste".toCharArray()));
  }

  @Test
  public void oPdfQuebraEmPaginasComTexto() throws Exception {
    arquivos.gravarPdf(destino, "Tarefa concluída às 15:07\n".repeat(150));
    try (var pdf =
        new PdfRenderer(
            ParcelFileDescriptor.open(arquivo, ParcelFileDescriptor.MODE_READ_ONLY))) {
      assertTrue(pdf.getPageCount() > 1);
      try (var pagina = pdf.openPage(pdf.getPageCount() - 1)) {
        var imagem =
            Bitmap.createBitmap(pagina.getWidth(), pagina.getHeight(), Bitmap.Config.ARGB_8888);
        imagem.eraseColor(Color.WHITE);
        pagina.render(imagem, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        assertTrue("última página em branco", temTinta(imagem));
      }
    }
  }

  private static boolean temTinta(Bitmap imagem) {
    for (int y = 0; y < imagem.getHeight(); y++)
      for (int x = 0; x < imagem.getWidth(); x++)
        if (Color.luminance(imagem.getPixel(x, y)) < 0.4f) return true;
    return false;
  }
}

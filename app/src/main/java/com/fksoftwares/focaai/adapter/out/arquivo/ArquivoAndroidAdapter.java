package com.fksoftwares.focaai.adapter.out.arquivo;

import android.content.ContentResolver;
import android.net.Uri;
import com.fksoftwares.focaai.adapter.out.persistencia.RetratoDoBanco;
import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/** Usa o seletor do sistema, então o app não pede acesso aos arquivos do aparelho. */
public final class ArquivoAndroidAdapter implements ArquivoPort {
  private final ContentResolver arquivos;
  private final RetratoDoBanco retrato;
  private final Cofre cofre = new Cofre();

  public ArquivoAndroidAdapter(ContentResolver arquivos, RetratoDoBanco retrato) {
    this.arquivos = arquivos;
    this.retrato = retrato;
  }

  @Override
  public void gravarPdf(String destino, String texto) {
    try (var saida = abrirSaida(destino)) {
      new PaginasPdf().escrever(texto, saida);
    } catch (IOException erro) {
      throw naoGravou();
    }
  }

  @Override
  public void gravarTexto(String destino, String texto) {
    try (var saida = abrirSaida(destino)) {
      saida.write(texto.getBytes(StandardCharsets.UTF_8));
    } catch (IOException erro) {
      throw naoGravou();
    }
  }

  @Override
  public void criarCopia(String destino, char[] senha) {
    try (var saida = abrirSaida(destino)) {
      cofre.trancar(retrato.tirar().getBytes(StandardCharsets.UTF_8), senha, saida);
    } catch (IOException | GeneralSecurityException erro) {
      throw naoGravou();
    }
  }

  @Override
  public void restaurarCopia(String origem, char[] senha) {
    try (var entrada = abrirEntrada(origem)) {
      retrato.recolocar(new String(cofre.abrir(entrada, senha), StandardCharsets.UTF_8));
    } catch (IOException | GeneralSecurityException | RuntimeException erro) {
      throw new RegraVioladaException("Confira a senha e o arquivo. Seus dados não mudaram.");
    }
  }

  private OutputStream abrirSaida(String destino) throws IOException {
    var saida = arquivos.openOutputStream(Uri.parse(destino), "wt");
    if (saida == null) throw new FileNotFoundException(destino);
    return saida;
  }

  private InputStream abrirEntrada(String origem) throws IOException {
    var entrada = arquivos.openInputStream(Uri.parse(origem));
    if (entrada == null) throw new FileNotFoundException(origem);
    return entrada;
  }

  private RegraVioladaException naoGravou() {
    return new RegraVioladaException("Não consegui gravar nesse lugar. Escolha outra pasta.");
  }
}

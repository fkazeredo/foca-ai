package com.fksoftwares.focaai.adapter.out.arquivo;

import android.content.ContentResolver;
import android.net.Uri;
import com.fksoftwares.focaai.adapter.out.persistencia.RetratoDoBanco;
import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.domain.relatorio.Documento;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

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
  public void gravarRelatorio(String destino, Documento documento) {
    try (var saida = abrirSaida(destino)) {
      new RelatorioPdf(documento).escrever(saida);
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
    var conteudo = retrato.tirar().getBytes(StandardCharsets.UTF_8);
    try (var saida = abrirSaida(destino)) {
      cofre.trancar(conteudo, senha, saida);
    } catch (IOException | GeneralSecurityException erro) {
      throw naoGravou();
    }
    conferir(destino, senha, conteudo);
  }

  /** Abre o arquivo que acabou de ser gravado. Só existe backup se ele voltar igual. */
  private void conferir(String destino, char[] senha, byte[] conteudo) {
    boolean igual;
    try (var entrada = abrirEntrada(destino)) {
      igual = Arrays.equals(conteudo, cofre.abrir(entrada, senha));
    } catch (IOException | GeneralSecurityException | RuntimeException erro) {
      igual = false;
    }
    RegraVioladaException.exigir(igual, Frase.ERRO_COPIA_NAO_CONFERIU);
  }

  @Override
  public void restaurarCopia(String origem, char[] senha) {
    try (var entrada = abrirEntrada(origem)) {
      retrato.recolocar(new String(cofre.abrir(entrada, senha), StandardCharsets.UTF_8));
    } catch (IOException | GeneralSecurityException | RuntimeException erro) {
      throw new RegraVioladaException(Frase.ERRO_SENHA_OU_ARQUIVO);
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
    return new RegraVioladaException(Frase.ERRO_NAO_GRAVOU);
  }
}

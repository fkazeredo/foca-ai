package com.fksoftwares.focaai.adapter.out.arquivo;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** AES-GCM com chave derivada da senha. Senha errada ou arquivo alterado falham ao abrir. */
final class Cofre {
  private static final int VERSAO = 2;
  private static final int ITERACOES = 600_000;
  private static final int LIMITE = 64_000_000;

  void trancar(byte[] conteudo, char[] senha, OutputStream destino)
      throws IOException, GeneralSecurityException {
    var sorteio = new SecureRandom();
    var sal = new byte[16];
    var vetor = new byte[12];
    sorteio.nextBytes(sal);
    sorteio.nextBytes(vetor);
    var cifrado = cifra(Cipher.ENCRYPT_MODE, senha, sal, vetor).doFinal(conteudo);
    var saida = new DataOutputStream(destino);
    saida.writeInt(VERSAO);
    saida.write(sal);
    saida.write(vetor);
    saida.writeInt(cifrado.length);
    saida.write(cifrado);
    saida.flush();
  }

  byte[] abrir(InputStream origem, char[] senha) throws IOException, GeneralSecurityException {
    var entrada = new DataInputStream(origem);
    if (entrada.readInt() != VERSAO) throw new IOException("Versão desconhecida");
    var sal = new byte[16];
    var vetor = new byte[12];
    entrada.readFully(sal);
    entrada.readFully(vetor);
    int tamanho = entrada.readInt();
    if (tamanho < 16 || tamanho > LIMITE) throw new IOException("Tamanho inválido");
    var cifrado = new byte[tamanho];
    entrada.readFully(cifrado);
    return cifra(Cipher.DECRYPT_MODE, senha, sal, vetor).doFinal(cifrado);
  }

  private Cipher cifra(int modo, char[] senha, byte[] sal, byte[] vetor)
      throws GeneralSecurityException {
    var chave =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(new PBEKeySpec(senha, sal, ITERACOES, 256));
    var cifra = Cipher.getInstance("AES/GCM/NoPadding");
    cifra.init(
        modo, new SecretKeySpec(chave.getEncoded(), "AES"), new GCMParameterSpec(128, vetor));
    return cifra;
  }
}

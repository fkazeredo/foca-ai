package com.fksoftwares.focaai.adapter.shared;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.item.Resposta;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.stream.Collectors;

/** Como um aviso viaja entre o sistema e o aplicativo. */
public final class AvisoIntent {
  public static final String ENTREGAR = "com.fksoftwares.focaai.ENTREGAR";
  public static final String RESPONDER = "com.fksoftwares.focaai.RESPONDER";
  public static final String PARAR_SOM = "com.fksoftwares.focaai.PARAR_SOM";

  private static final String RECEPTOR = ".adapter.in.aviso.AvisosReceiver";
  private static final String TELA_DE_ALARME = ".adapter.in.ui.AlarmeActivity";
  private static final String POP_UP = ".adapter.in.ui.PopUpActivity";
  private static final String TELA_PRINCIPAL = ".adapter.in.ui.MainActivity";
  private static final String DESTINO = "destino";
  private static final int MARCAS =
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

  private AvisoIntent() {}

  public static PendingIntent receptor(Context contexto, String acao, Aviso aviso, int codigo) {
    return PendingIntent.getBroadcast(
        contexto, codigo, escrever(para(contexto, RECEPTOR).setAction(acao), aviso), MARCAS);
  }

  /** Começar uma tarefa ou passar por uma regra abre o app; o resto se resolve ali mesmo. */
  public static PendingIntent resposta(Context contexto, Aviso aviso, Resposta resposta) {
    if (resposta.acao() == Acao.FOCO) return telaPrincipal(contexto, destinoDoFoco(aviso));
    if (resposta.temRegra()) return telaPrincipal(contexto, destinoDaRegra(aviso, resposta));
    var intent =
        escrever(para(contexto, RECEPTOR).setAction(RESPONDER), aviso)
            .putExtra("resposta", resposta.acao().name())
            .putExtra("proximo", resposta.proximo().map(Passo::name).orElse(null));
    int codigo = 31 * codigo(aviso) + resposta.rotulo().toString().hashCode();
    return PendingIntent.getBroadcast(contexto, codigo, intent, MARCAS);
  }

  public static String destinoDoFoco(Aviso aviso) {
    return "comecar/" + aviso.item().orElseThrow() + "/" + aviso.dia().orElseThrow();
  }

  /** A regra aparece no app, onde a exceção pede espera e motivo. */
  public static String destinoDaRegra(Aviso aviso, Resposta resposta) {
    return "freio/"
        + aviso.item().orElseThrow()
        + "/"
        + aviso.dia().orElseThrow()
        + "/"
        + resposta.acao().name();
  }

  public static PendingIntent telaDeAlarme(Context contexto, Aviso aviso, int codigo) {
    var intent =
        escrever(para(contexto, TELA_DE_ALARME), aviso)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    return PendingIntent.getActivity(contexto, codigo, intent, MARCAS);
  }

  public static Intent popUp(Context contexto, Aviso aviso) {
    return escrever(para(contexto, POP_UP), aviso).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  }

  public static PendingIntent telaPrincipal(Context contexto, String destino) {
    return PendingIntent.getActivity(
        contexto, destino.hashCode(), abrir(contexto, destino), MARCAS);
  }

  public static Intent abrir(Context contexto, String destino) {
    return para(contexto, TELA_PRINCIPAL)
        .putExtra(DESTINO, destino)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
  }

  /** Uma tela do app ou algo que veio de outro: um produto compartilhado, uma mensagem. */
  public static String destino(Intent intent) {
    if (Intent.ACTION_SEND.equals(intent.getAction()))
      return calma(Caminho.COMPRAR, intent.getCharSequenceExtra(Intent.EXTRA_TEXT));
    if (Intent.ACTION_PROCESS_TEXT.equals(intent.getAction()))
      return calma(
          Caminho.RESPONDER, intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT));
    return intent.getStringExtra(DESTINO);
  }

  private static String calma(Caminho caminho, CharSequence texto) {
    return "calma/nova/" + caminho.name() + "/" + Uri.encode(texto == null ? "" : texto.toString());
  }

  private static Intent para(Context contexto, String classe) {
    return new Intent()
        .setClassName(contexto.getPackageName(), "com.fksoftwares.focaai" + classe);
  }

  private static Intent escrever(Intent intent, Aviso aviso) {
    return intent
        .putExtra("tipo", aviso.tipo().name())
        .putExtra("item", aviso.item().map(Id::valor).orElse(null))
        .putExtra("dia", aviso.dia().map(LocalDate::toString).orElse(null))
        .putExtra("passo", aviso.passo().map(Passo::name).orElse(null))
        .putExtra("titulo", aviso.titulo())
        .putExtra("quando", aviso.quando().toString())
        .putExtra("intensidade", aviso.intensidade().name())
        .putStringArrayListExtra(
            "juntos",
            aviso.juntos().stream()
                .map(AvisoIntent::resumir)
                .collect(Collectors.toCollection(ArrayList::new)));
  }

  /** Os outros itens do mesmo aviso chegam na mesma hora: o título fica por último. */
  private static String resumir(Aviso junto) {
    return String.join(
        "|",
        junto.item().orElseThrow().valor(),
        junto.dia().orElseThrow().toString(),
        junto.passo().orElseThrow().name(),
        junto.intensidade().name(),
        junto.quando().toString(),
        junto.titulo());
  }

  private static Aviso recompor(String resumo) {
    var partes = resumo.split("\\|", 6);
    return new Aviso(
        TipoDeAviso.ITEM,
        Id.de(partes[0]),
        LocalDate.parse(partes[1]),
        Passo.valueOf(partes[2]),
        partes[5],
        LocalDateTime.parse(partes[4]),
        Intensidade.valueOf(partes[3]));
  }

  public static Aviso ler(Intent intent) {
    var item = intent.getStringExtra("item");
    var dia = intent.getStringExtra("dia");
    var passo = intent.getStringExtra("passo");
    var juntos = intent.getStringArrayListExtra("juntos");
    var aviso = new Aviso(
        TipoDeAviso.valueOf(intent.getStringExtra("tipo")),
        item == null ? null : Id.de(item),
        dia == null ? null : LocalDate.parse(dia),
        passo == null ? null : Passo.valueOf(passo),
        intent.getStringExtra("titulo"),
        LocalDateTime.parse(intent.getStringExtra("quando")),
        Intensidade.valueOf(intent.getStringExtra("intensidade")));
    return juntos == null
        ? aviso
        : aviso.com(
            juntos.stream().map(AvisoIntent::recompor).collect(Collectors.toList()));
  }

  public static Resposta lerResposta(Intent intent) {
    var proximo = intent.getStringExtra("proximo");
    return Resposta.reconstituir(
        Acao.valueOf(intent.getStringExtra("resposta")),
        proximo == null ? null : Passo.valueOf(proximo));
  }

  /** Cada item tem uma notificação só: a conversa nova substitui a anterior. */
  public static int codigo(Aviso aviso) {
    return aviso.item().map(AvisoIntent::codigo).orElseGet(() -> codigo(aviso.tipo()));
  }

  public static int codigo(Id item) {
    return ("item" + item.valor()).hashCode();
  }

  public static int codigo(TipoDeAviso tipo) {
    return tipo.name().hashCode();
  }
}

package com.fksoftwares.focaai.adapter.shared;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;

/** Como um aviso viaja entre o sistema e o aplicativo. */
public final class AvisoIntent {
  public static final String ENTREGAR = "com.fksoftwares.focaai.ENTREGAR";
  public static final String SONECA = "com.fksoftwares.focaai.SONECA";
  public static final String ADIAR = "com.fksoftwares.focaai.ADIAR";
  public static final String DISPENSAR = "com.fksoftwares.focaai.DISPENSAR";
  public static final String CONCLUIR = "com.fksoftwares.focaai.CONCLUIR";

  private static final String RECEPTOR = ".adapter.in.aviso.AvisosReceiver";
  private static final String TELA_DE_ALARME = ".adapter.in.ui.AlarmeActivity";
  private static final String TELA_PRINCIPAL = ".adapter.in.ui.MainActivity";
  private static final String DESTINO = "destino";
  private static final int MARCAS =
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

  private AvisoIntent() {}

  public static PendingIntent receptor(Context contexto, String acao, Aviso aviso, int codigo) {
    return PendingIntent.getBroadcast(
        contexto, codigo, escrever(para(contexto, RECEPTOR).setAction(acao), aviso), MARCAS);
  }

  public static PendingIntent telaDeAlarme(Context contexto, Aviso aviso, int codigo) {
    var intent =
        escrever(para(contexto, TELA_DE_ALARME), aviso)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    return PendingIntent.getActivity(contexto, codigo, intent, MARCAS);
  }

  public static PendingIntent telaPrincipal(Context contexto, String destino) {
    var intent =
        para(contexto, TELA_PRINCIPAL)
            .putExtra(DESTINO, destino)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    return PendingIntent.getActivity(contexto, destino.hashCode(), intent, MARCAS);
  }

  public static String destino(Intent intent) {
    return intent.getStringExtra(DESTINO);
  }

  private static Intent para(Context contexto, String classe) {
    return new Intent()
        .setClassName(contexto.getPackageName(), "com.fksoftwares.focaai" + classe);
  }

  private static Intent escrever(Intent intent, Aviso aviso) {
    return intent
        .putExtra("tipo", aviso.tipo().name())
        .putExtra("origem", aviso.origem().map(Id::valor).orElse(null))
        .putExtra("titulo", aviso.titulo())
        .putExtra("quando", aviso.quando().toString())
        .putExtra("intensidade", aviso.intensidade().name());
  }

  public static Aviso ler(Intent intent) {
    var origem = intent.getStringExtra("origem");
    return new Aviso(
        TipoDeAviso.valueOf(intent.getStringExtra("tipo")),
        origem == null ? null : Id.de(origem),
        intent.getStringExtra("titulo"),
        LocalDateTime.parse(intent.getStringExtra("quando")),
        Intensidade.valueOf(intent.getStringExtra("intensidade")));
  }

  /** Identifica a notificação de um item, para a nova substituir a anterior. */
  public static int codigo(Aviso aviso) {
    return (aviso.tipo().name() + aviso.origem().map(Id::valor).orElse("")).hashCode();
  }
}

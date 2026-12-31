package com.fksoftwares.focaai.adapter.in.aviso;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.fksoftwares.focaai.adapter.shared.AvisoIntent;
import com.fksoftwares.focaai.configuration.FocaAiApplication;

/** Traduz os toques do sistema e das notificações para a porta de entrada dos avisos. */
public final class AvisosReceiver extends BroadcastReceiver {
  @Override
  public void onReceive(Context contexto, Intent intent) {
    var app = FocaAiApplication.de(contexto);
    var avisos = app.casos().responderAvisos;
    var aviso = AvisoIntent.ler(intent);
    var pendente = goAsync();
    app.executar(
        () -> {
          switch (intent.getAction()) {
            case AvisoIntent.ENTREGAR:
              avisos.entregar(aviso);
              break;
            case AvisoIntent.SONECA:
              avisos.entregarSoneca(aviso);
              break;
            case AvisoIntent.ADIAR:
              avisos.adiar(aviso);
              break;
            case AvisoIntent.CONCLUIR:
              avisos.concluir(aviso);
              break;
            default:
              avisos.dispensar(aviso);
          }
        },
        pendente::finish);
  }
}

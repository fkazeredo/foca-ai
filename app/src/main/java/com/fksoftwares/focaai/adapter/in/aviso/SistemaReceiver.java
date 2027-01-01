package com.fksoftwares.focaai.adapter.in.aviso;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.fksoftwares.focaai.configuration.FocaAiApplication;

/** O aparelho reiniciou, mudou de hora ou de fuso: refaz a contagem e os avisos. */
public final class SistemaReceiver extends BroadcastReceiver {
  @Override
  public void onReceive(Context contexto, Intent intent) {
    var app = FocaAiApplication.de(contexto);
    var pendente = goAsync();
    app.executar(
        () -> {
          app.casos().dias.fechar();
          app.casos().foco.sincronizar(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()));
          app.casos().programarAvisos.programar();
        },
        pendente::finish);
  }
}

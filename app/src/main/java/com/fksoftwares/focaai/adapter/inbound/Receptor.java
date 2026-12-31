package com.fksoftwares.focaai.adapter.inbound;

import android.content.*;
import com.fksoftwares.focaai.adapter.out.Alarmes;
import com.fksoftwares.focaai.configuration.App;

public final class Receptor extends BroadcastReceiver {
  @Override
  public void onReceive(Context ctx, Intent intent) {
    var app = (App) ctx.getApplicationContext();
    var result = goAsync();
    app.pronto(
        () -> {
          app.estado.sincronizar(
              System.currentTimeMillis(),
              android.os.SystemClock.elapsedRealtime(),
              Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()));
          Alarmes.executar(app, app.estado, intent);
          app.salvar(result::finish);
        });
  }
}

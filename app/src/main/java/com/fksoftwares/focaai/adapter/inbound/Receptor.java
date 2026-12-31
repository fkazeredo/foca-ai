package com.fksoftwares.focaai.adapter.inbound;

import android.content.*;
import com.fksoftwares.focaai.configuration.App;
import com.fksoftwares.focaai.adapter.out.Alarmes;

public final class Receptor extends BroadcastReceiver {
    @Override public void onReceive(Context ctx,Intent intent){
        var app=(App)ctx.getApplicationContext();
        var result=goAsync();
        app.pronto(()->{
            Alarmes.executar(app,app.estado,intent);
            app.salvar(result::finish);
        });
    }
}

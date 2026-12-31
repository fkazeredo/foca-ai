package com.fksoftwares.focaai.adapter.inbound;

import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.adapter.out.Alarmes;

public final class Atalhos extends AppWidgetProvider {
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){
        var v=new RemoteViews(c.getPackageName(),R.layout.atalhos);
        v.setOnClickPendingIntent(R.id.a0,Alarmes.abrir(c,"foco"));
        v.setOnClickPendingIntent(R.id.a1,Alarmes.abrir(c,"novo"));
        v.setOnClickPendingIntent(R.id.a2,Alarmes.abrir(c,"pausa"));
        m.updateAppWidget(ids,v);
    }
}

package com.fksoftwares.focaai.adapter.ui;

import androidx.lifecycle.ViewModel;
import com.fksoftwares.focaai.application.*;
import com.fksoftwares.focaai.domain.*;
import java.time.*;
import java.util.*;

public final class Painel extends ViewModel {
    public Caderno c;
    public String tela="Hoje",origem="Hoje",tipo="Tarefa",vinculo="";
    public LocalDate data=LocalDate.now();
    public Item atual;
    public void abrir(String destino){
        if(!tela.equals(destino))origem=tela;
        tela=destino;
    }
    public void novo(String tipo,LocalDate d){
        this.tipo=tipo;data=d;atual=null;abrir("Novo");
    }
    public void detalhes(Item t,LocalDate d){
        atual=t;data=d;abrir("Detalhes");
    }
    public void destino(String alvo){
        if(alvo==null)return;
        switch(alvo){
            case "novo" -> novo("Tarefa",LocalDate.now());
            case "foco" -> abrir("Foco");
            case "rua" -> abrir("Modo Rua");
            case "pausa" -> abrir("Um minuto");
            case "dica" -> abrir("Ajuda");
            default -> {
                Item t=c.agenda().buscar(alvo);
                if(t!=null)detalhes(t,LocalDate.now());
            }
        }
    }
    public List<Item> pendentes(LocalDate d){
        var lista=c.agenda().dia(d);
        lista.removeIf(t->!t.pendente(d));
        return lista;
    }
    public void salvar(Item novo){
        c.agenda().adicionar(atual==null?novo:atual.revisar(novo));
        data=LocalDate.parse(novo.data());
        abrir(data.equals(LocalDate.now())?"Hoje":"Agenda");
    }
}

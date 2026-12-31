package com.fksoftwares.focaai.domain;

import java.util.*;
public final class Resumo {
    private Resumo(){}
    public static String utilidade(List<String> respostas){
        int sim=0,total=0;
        for(String r:respostas){
            if(r.equals("Sim"))sim++;
            if(r.equals("Sim")||r.equals("Não")||r.equals("Em parte"))total++;
        }
        return total==0?"Sem dados":sim+" de "+total;
    }
}

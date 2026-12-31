package com.fksoftwares.focaai.domain;

public final class Planejamento {
    private Planejamento(){}
    public static long livre(long minutos,int preparo,int trajeto){
        return Math.max(0,minutos-preparo-trajeto);
    }
}

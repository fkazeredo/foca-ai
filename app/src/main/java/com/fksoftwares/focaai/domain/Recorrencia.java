package com.fksoftwares.focaai.domain;

import java.time.LocalDate;

public enum Recorrencia {
    UNICA,DIARIA,UTEIS,SEMANAL,MENSAL;
    public boolean ocorre(LocalDate origem, LocalDate dia) {
        if(dia.isBefore(origem))return false;
        return switch(this) {
            case UNICA -> origem.equals(dia);
            case DIARIA -> true;
            case UTEIS -> dia.getDayOfWeek().getValue()<=5;
            case SEMANAL -> dia.getDayOfWeek()==origem.getDayOfWeek();
            case MENSAL -> dia.getDayOfMonth()==Math.min(origem.getDayOfMonth(),dia.lengthOfMonth());
        };
    }
}

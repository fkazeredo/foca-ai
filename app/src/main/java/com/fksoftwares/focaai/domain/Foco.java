package com.fksoftwares.focaai.domain;

public record Foco(long inicio, long segundos, long duracao, boolean pausado) {
    public static Foco iniciar(long agora,long total) {
        if(total<0) throw new IllegalArgumentException();
        return new Foco(agora,0,total,false);
    }
    public long decorrido(long agora) {
        long tempo = segundos + (pausado ? 0 : Math.max(0,agora-inicio)/1000);
        return duracao==0 ? tempo : Math.min(tempo,duracao);
    }
    public long restante(long agora) {return duracao-decorrido(agora);}
    public Foco pausar(long agora) {
        if(pausado) throw new IllegalStateException();
        return new Foco(agora,decorrido(agora),duracao,true);
    }
    public Foco retomar(long agora) {
        if(!pausado) throw new IllegalStateException();
        return new Foco(agora,segundos,duracao,false);
    }
    public long fim() { return pausado || duracao==0 ? 0 : inicio+(duracao-segundos)*1000; }
}

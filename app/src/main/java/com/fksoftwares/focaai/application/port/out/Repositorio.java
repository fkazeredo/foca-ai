package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.application.Caderno;
public interface Repositorio {
    Caderno ler();
    void salvar(Caderno estado);
}

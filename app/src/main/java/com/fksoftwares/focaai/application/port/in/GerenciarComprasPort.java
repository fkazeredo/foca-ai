package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.compra.ItemDeCompra;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;

public interface GerenciarComprasPort {
  List<ItemDeCompra> listar();

  void incluir(Titulo nome);

  void alternar(Id id);

  void tirarComprados();
}

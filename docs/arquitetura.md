# Arquitetura e validação

O módulo app agrupa o código por pacotes sob com.fksoftwares.focaai. O domínio Java controla recorrência, etapas, saldo, decisões e transições da sessão. A aplicação coordena a agenda, o histórico, a seleção de alertas e o panorama. As portas de entrada expõem operações de foco e agenda. A porta de saída Repositorio separa o armazenamento do núcleo.

A composição de dependências ocorre em configuration.App. A interface Compose usa Painel. Os adaptadores Android cuidam de alarmes, ações de notificações, widget, exportação e banco Room. O armazenamento atual persiste o caderno em um registro JSON. Antes de evoluir o formato, testar a leitura de cópias anteriores. A persistência serializa as gravações em uma fila de execução.

## Riscos a verificar em aparelho

1. Reabrir uma rotina após encerrar o processo e conferir etapas, pista e saldo do timer.
2. Comparar aviso exato e aproximado, testar som com tela apagada, reinicialização e economia de bateria.
3. Validar negação e revogação das permissões sem perda dos dados internos.
4. Conferir captura e retomada com fontes ampliadas, teclado e TalkBack.
5. Exportar, restaurar e tentar importar uma cópia corrompida. Conferir a preservação do banco após recusa.
6. Conferir que notificações discretas e o widget ocultam valores e notas.

Os testes JVM incluem regras de dependência com ArchUnit. O teste instrumentado percorre a captura e a pausa. A matriz manual permanece necessária para comportamento de fabricantes e acessibilidade.


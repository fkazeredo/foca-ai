# Manutenção

- `docs/manual.md` é a referência de como o app se comporta. Leia antes de mudar uma funcionalidade e atualize no mesmo commit da mudança.
- Preserve um único módulo Gradle. Java 17 em tudo, Kotlin somente em Compose e nos testes de tela.
- Siga os sufixos de `docs/arquitetura.md`. `Service` é serviço de domínio; `UseCase` implementa uma porta de entrada.
- Regra de negócio fica no agregado. Se um caso de uso está decidindo, mova a decisão para o domínio.
- Escreva primeiro um teste do comportamento e confirme a falha. Em correções, reproduza o defeito antes.
- Teste limites de tempo, duplicidade e falha de gravação quando fizerem diferença. Não teste acessadores.
- Hora, data, duração e dinheiro são escolhidos por toque, nunca digitados.
- Uma ação principal por tela. Textos em português, diretos e sem cobrança.
- Notificações do Modo Rua não revelam o motivo.
- Não use dados pessoais em testes, exemplos, commits ou logs.
- Só considere pronto com o GitHub Actions verde.

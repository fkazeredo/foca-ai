# Manutenção

- Preserve um único módulo. Use Java 17 para regras e adaptadores, Kotlin para Compose e testes de interface.
- Registre o caso de uso, escreva primeiro um teste observável e confirme que falha pelo motivo previsto. Faça a menor alteração que o atende e refatore mantendo a suíte verde.
- Para correções, reproduza o defeito com um teste de regressão. Inclua limites de tempo, duplicidade e falhas de persistência quando relevantes.
- Execute os comandos do README. Informe qualquer validação indisponível. Nunca remova uma verificação para obter uma execução verde.
- Evite dados pessoais, capturas de dados reais, chaves e arquivos locais em testes, commits e logs.
- Mantenha uma ação em destaque por contexto, textos em português e avisos discretos. Preserve a possibilidade de sair e retomar.


# Foca Aí

Organizador pessoal para Android 13 ou posterior: tarefas, rotinas, agenda, alarmes, foco e histórico em um app só. Funciona sem cadastro e sem internet.

## O que ele faz

- **Hoje** mostra uma coisa para fazer agora, o próximo passo e quanto tempo há até o próximo compromisso.
- **Agenda** tem dia, semana e mês. O trajeto e o preparo entram na conta.
- **Listas** reúne tarefas, rotinas, alarmes e compras.
- **Foco** conta o tempo com Pomodoro, Flowtime ou o seu próprio ritmo, e guarda o que surgir no meio.
- **Histórico** mostra o que foi feito, com hora, tempo de foco e estimativa comparada ao real.
- **Modo Rua** ajuda a manter o orçamento e a hora de voltar. **Um minuto** abre uma pausa antes de decidir.

A agenda e os alarmes são do próprio app. Ele não lê o calendário nem o relógio do aparelho.

## Instalar

O APK de cada build fica nos artefatos do GitHub Actions, com a versão no nome, como `foca_ai_v1_1_0.apk`. Sem a chave de assinatura cadastrada, o arquivo termina em `_sem_chave` e serve apenas para teste. Uma chave diferente impede a atualização por cima.

Os dados ficam no aparelho. Em Ajustes, a cópia de segurança gera um arquivo protegido por senha.

## Desenvolver

Requer JDK 17, Android SDK Platform 37.0 e Build Tools 36.0.0.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew connectedDebugAndroidTest
```

O segundo comando precisa de um emulador ou aparelho. No Windows, use `gradlew.bat`. A versão é definida em `app/build.gradle.kts`.

O [manual](docs/manual.md) descreve o comportamento de cada parte do app. Leia [a arquitetura](docs/arquitetura.md) antes de mudar a estrutura. A fonte Figtree é distribuída sob a licença em `licencas/`.

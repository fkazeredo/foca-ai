# Foca Aí

Organizador pessoal para Android 10 ou posterior. O app reúne agenda, tarefas, rotinas, foco e lembretes locais. Funciona sem cadastro. O ícone usa a arte em pixel art da foca com lápis.

## Primeiro uso

Na aba Hoje, toque em Adicionar e informe o título. Para receber lembretes, defina uma hora e permita notificações. Em Mais → Ajustes, confira o acesso aos horários exatos e teste um aviso. Com acesso negado, o sistema pode atrasar a entrega. Não dependa exclusivamente do app para avisos críticos.

Em Agenda, selecione uma data. Os pontos indicam dias com registros. Em Detalhes, salve uma pista para retomar a tarefa ou programe uma atividade após a conclusão. A edição da série altera todas as datas. Para dispensar uma ocorrência, abra o dia e toque em Pular hoje.

O Modo Rua usa gastos manuais, com reserva para a volta. Um minuto abre uma pausa opcional antes de uma decisão. Em Mais → Panorama, confira os registros do período. O cronômetro mede tempo registrado e não verifica a atividade realizada.

## Dados e instalação

O banco Room fica no armazenamento interno do app. O backup manual usa senha com criptografia autenticada. A restauração substitui o estado local. PDF e CSV exportados são legíveis por qualquer pessoa com acesso a esses arquivos. O ditado usa o reconhecedor escolhido no aparelho e solicita preferência offline. O serviço pode usar a rede conforme suas próprias configurações.

Agenda e alarmes são geridos dentro do Foca Aí. O agendamento de avisos em segundo plano usa AlarmManager. Não há acesso ao calendário do aparelho nem criação de despertadores no app Relógio. Os arquivos de teste do CI são assinados com a chave de depuração do ambiente. Antes de trocar de instalação, exporte uma cópia e guarde a senha. Uma chave diferente impede a atualização direta.

## Desenvolvimento

Um módulo Gradle em `app`. Use JDK 17, Android SDK Platform 37.0 e Build Tools 36.0.0. Configure ANDROID_HOME ou local.properties fora do controle de versão.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

O segundo comando requer um emulador ou aparelho de teste desbloqueado. No Windows, use gradlew.bat. O workflow Android publica o APK de depuração após a validação. Consulte também [arquitetura e qualidade](docs/arquitetura.md).

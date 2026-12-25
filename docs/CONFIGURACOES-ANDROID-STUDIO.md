# Configuração única do Android Studio

O projeto disponibiliza uma configuração compartilhada: **Gerar pacote completo**. Ela executa a tarefa Gradle `:packageAll`, que gera o instalador EXE do Windows e o APK Android de desenvolvimento e reúne ambos na pasta `dist/`.

## Como usar

1. Abra a pasta raiz do projeto (a que contém `settings.gradle.kts`).
2. Aguarde **File → Sync Project with Gradle Files**.
3. No seletor de configurações ao lado do botão Run, escolha **Gerar pacote completo**.
4. Clique em Run.

A configuração compartilhada está em `.idea/runConfigurations/Gerar_Pacote_Completo.xml`.

## Remover configurações antigas

As configurações antigas separadas de EXE e APK não são mais necessárias. Execute no PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\windows\remover-configuracoes-antigas-android-studio.ps1
```

O script lista os itens encontrados, pede confirmação digitando `REMOVER` e faz backup fora do projeto antes de apagar as duas configurações antigas e os scripts individuais de empacotamento.

Se elas ainda aparecerem na lista de configurações recentes do Android Studio, abra **Run → Edit Configurations**, selecione somente **Gerar instalador Windows (EXE)** e **Gerar APK Android (Debug)** e use o botão `-`. Não remova **Executar Tormenta Livros**, `androidApp` ou `desktop`.

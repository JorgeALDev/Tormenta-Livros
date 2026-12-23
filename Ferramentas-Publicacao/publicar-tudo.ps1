[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

# A pasta Ferramentas-Publicacao fica dentro da raiz do projeto.
$FerramentasDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Raiz = Split-Path -Parent $FerramentasDir
$Proprietario = 'JorgeALDev'
$Repositorio = 'Tormenta-Livros'
$NomeCompleto = "$Proprietario/$Repositorio"
$UrlRemota = "https://github.com/$NomeCompleto.git"
$Tag = 'v1.0.0'
$Descricao = 'Biblioteca desktop de leitura para Tormenta20, com catálogo, pesquisa e leitor integrado em abas.'

function Parar([string]$Mensagem) {
    Write-Host "`nERRO: $Mensagem" -ForegroundColor Red
    Write-Host 'Os arquivos desta pasta foram preservados para permitir uma nova tentativa.' -ForegroundColor Yellow
    exit 1
}

function Executar-Git([string[]]$Argumentos) {
    & git @Argumentos
    if ($LASTEXITCODE -ne 0) { Parar "O comando git $($Argumentos -join ' ') falhou." }
}

function Obter-Comando([string]$Nome) {
    $cmd = Get-Command $Nome -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Atualizar-PATH {
    $machinePath = [Environment]::GetEnvironmentVariable('Path', 'Machine')
    $userPath = [Environment]::GetEnvironmentVariable('Path', 'User')
    $env:Path = "$machinePath;$userPath;$env:LOCALAPPDATA\Microsoft\WinGet\Links;$env:ProgramFiles\GitHub CLI"
}

function Agendar-Limpeza([string]$Pasta) {
    # A limpeza é iniciada por um CMD temporário para excluir também o próprio .ps1
    # depois que este processo do PowerShell terminar de executá-lo.
    $cmdTemporario = Join-Path $env:TEMP ("remover-ferramentas-tormenta-{0}.cmd" -f ([guid]::NewGuid().ToString('N')))
    $conteudo = @"
@echo off
timeout /t 3 /nobreak >nul
rmdir /s /q "$Pasta"
del "%~f0"
"@
    [System.IO.File]::WriteAllText($cmdTemporario, $conteudo, [System.Text.Encoding]::ASCII)
    Start-Process -FilePath $env:ComSpec -ArgumentList @('/c', "`"$cmdTemporario`"") -WindowStyle Hidden | Out-Null
}

Write-Host '============================================================' -ForegroundColor Cyan
Write-Host ' PUBLICAR TORMENTA LIVROS — CÓDIGO + RELEASE' -ForegroundColor Cyan
Write-Host '============================================================' -ForegroundColor Cyan
Write-Host "Raiz detectada: $Raiz" -ForegroundColor Gray

if (-not (Test-Path (Join-Path $Raiz 'settings.gradle.kts')) -or -not (Test-Path (Join-Path $Raiz 'gradlew.bat'))) {
    Parar 'A pasta Ferramentas-Publicacao precisa estar diretamente dentro de TORMENTA 20 LIVROS.'
}

$GitExe = Obter-Comando 'git'
if (-not $GitExe) { Parar 'Git não encontrado. Instale Git for Windows e execute novamente.' }

# Instala GitHub CLI apenas se for necessário.
$GhExe = Obter-Comando 'gh'
if (-not $GhExe) {
    $WingetExe = Obter-Comando 'winget'
    if (-not $WingetExe) { Parar 'GitHub CLI (gh) não encontrado e winget indisponível. Instale https://cli.github.com/ e tente novamente.' }
    Write-Host 'Instalando GitHub CLI pelo winget...' -ForegroundColor Yellow
    & $WingetExe install --id GitHub.cli --exact --source winget --accept-source-agreements --accept-package-agreements
    if ($LASTEXITCODE -ne 0) { Parar 'Falha ao instalar GitHub CLI.' }
    Atualizar-PATH
    $GhExe = Obter-Comando 'gh'
    if (-not $GhExe) {
        foreach ($candidato in @("$env:ProgramFiles\GitHub CLI\gh.exe", "$env:LOCALAPPDATA\Microsoft\WinGet\Links\gh.exe")) {
            if (Test-Path $candidato) { $GhExe = $candidato; break }
        }
    }
}
if (-not $GhExe) { Parar 'GitHub CLI foi instalado, mas ainda não está disponível no PATH. Feche e reabra o terminal.' }

# Autenticação oficial do GitHub CLI.
& $GhExe auth status --hostname github.com *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Será aberta a autenticação do GitHub no navegador.' -ForegroundColor Yellow
    & $GhExe auth login --hostname github.com --git-protocol https --web --scopes 'repo,workflow'
    if ($LASTEXITCODE -ne 0) { Parar 'Não foi possível autenticar no GitHub.' }
}
$Login = (& $GhExe api user --jq '.login' 2>$null | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or $Login -ne $Proprietario) { Parar "Conta autenticada '$Login'. O destino exige '$Proprietario'." }

# Confirma todos os arquivos necessários do projeto antes de iniciar o Git.
$PastaAssets = 'desktop/src/desktopMain/composeResources/files/assets'
$Capas = @(
    'ameacas-de-arton.png', 'atlas-de-arton.png', 'bestiario-de-arton.png',
    'coracao-de-rubi.png', 'deuses-de-arton.png', 'guia-de-npcs.png',
    'guia-deuses-menores.png', 'herois-de-arton.png', 'libertacao-de-valkaria.png',
    'livro-base.png', 'voz-das-mares.png'
)
foreach ($capa in $Capas) {
    $arquivo = Join-Path $Raiz "$PastaAssets/covers/$capa"
    if (-not (Test-Path $arquivo)) { Parar "Está faltando a capa: $arquivo" }
}
foreach ($arquivo in @(
    "$PastaAssets/branding/tormenta-logo.png",
    "$PastaAssets/branding/tormenta-app.ico",
    "$PastaAssets/fonts/OFL-NOTO.txt",
    'docs/RELEASE-NOTES-v1.0.0.md'
)) {
    if (-not (Test-Path (Join-Path $Raiz $arquivo))) { Parar "Está faltando o arquivo obrigatório: $arquivo" }
}

Push-Location $Raiz
try {
    # Inicializa Git apenas quando a pasta ainda não é um repositório.
    & git rev-parse --is-inside-work-tree *> $null
    if ($LASTEXITCODE -ne 0) { Executar-Git @('init', '-b', 'main') }

    # Exclui a pasta temporária apenas neste clone local, sem adicionar regra
    # de ferramentas ao .gitignore versionado.
    $GitDirRel = (& git rev-parse --git-dir).Trim()
    if (-not [System.IO.Path]::IsPathRooted($GitDirRel)) { $GitDirRel = Join-Path $Raiz $GitDirRel }
    $ExcludeFile = Join-Path $GitDirRel 'info/exclude'
    $ExcludeFolder = '/Ferramentas-Publicacao/'
    if (-not (Test-Path $ExcludeFile)) { New-Item -ItemType File -Path $ExcludeFile -Force | Out-Null }
    $excludeText = Get-Content $ExcludeFile -Raw -ErrorAction SilentlyContinue
    if ($excludeText -notmatch '(?m)^/Ferramentas-Publicacao/?$') {
        Add-Content -Path $ExcludeFile -Value $ExcludeFolder -Encoding ASCII
    }

    # Proteção contra um origin previamente configurado para outro projeto.
    $origin = (& git remote get-url origin 2>$null | Out-String).Trim()
    if ($LASTEXITCODE -eq 0 -and $origin -and $origin -notmatch '^https://github\.com/JorgeALDev/Tormenta-Livros(\.git)?$|^git@github\.com:JorgeALDev/Tormenta-Livros\.git$') {
        Parar "O origin atual aponta para outro projeto: $origin. Não vou substituí-lo automaticamente."
    }

    # Identidade de commit sem expor e-mail pessoal.
    $nomeGit = (& git config user.name 2>$null | Out-String).Trim()
    if (-not $nomeGit) { Executar-Git @('config', 'user.name', $Proprietario) }
    $emailGit = (& git config user.email 2>$null | Out-String).Trim()
    if (-not $emailGit) { Executar-Git @('config', 'user.email', '174049169+JorgeALDev@users.noreply.github.com') }

    if ((& git rev-parse --verify HEAD 2>$null) -and $LASTEXITCODE -eq 0) {
        Executar-Git @('branch', '-M', 'main')
    } else {
        & git symbolic-ref HEAD refs/heads/main
        if ($LASTEXITCODE -ne 0) { Parar 'Não foi possível configurar a branch main.' }
    }

    Executar-Git @('add', '--all')
    $Arquivos = @(& git diff --cached --name-only)
    if ($LASTEXITCODE -ne 0) { Parar 'Não foi possível listar os arquivos preparados para commit.' }

    $Proibidos = @($Arquivos | Where-Object {
        $_ -match '(^|/)(local\.properties|\.env($|\.)|credentials[^/]*|secrets?[^/]*)$' -or
        $_ -match '(^|/)build/' -or
        $_ -match '\.(exe|msi|zip|rar|pdf|jks|keystore|p12|pfx|pem|key)$' -or
        $_ -match '(^|/)(session|settings|my-books)\.json$' -or
        $_ -match '^Ferramentas-Publicacao/'
    })
    if ($Proibidos.Count -gt 0) {
        Write-Host ($Proibidos -join "`n") -ForegroundColor Red
        Parar 'Há arquivos locais, binários ou ferramentas temporárias preparados. Nada foi enviado.'
    }

    Write-Host "`nArquivos preparados: $($Arquivos.Count)" -ForegroundColor Cyan
    Write-Host 'As ferramentas temporárias estão excluídas localmente e não entrarão no commit.' -ForegroundColor Green
    Write-Host 'Builds, EXE/MSI, ZIP/RAR, PDFs, credenciais e dados de sessão não serão enviados.' -ForegroundColor Yellow
    & git status --short

    Write-Host "`nDestino: https://github.com/$NomeCompleto" -ForegroundColor Green
    Write-Host 'Visibilidade: PÚBLICA | Branch: main | Release: v1.0.0' -ForegroundColor Yellow
    $confirmacao = Read-Host "Digite PUBLICAR para enviar o código e criar a Release"
    if ($confirmacao -cne 'PUBLICAR') { Parar 'Operação cancelada. Nenhum envio foi realizado.' }

    & git diff --cached --quiet
    if ($LASTEXITCODE -eq 1) {
        Executar-Git @('commit', '-m', 'chore: primeira publicação do Tormenta Livros')
    } elseif ($LASTEXITCODE -ne 0) {
        Parar 'Não foi possível verificar as alterações preparadas.'
    } else {
        Write-Host 'Não há mudanças locais novas para commit.' -ForegroundColor Yellow
    }

    # Cria o repositório público vazio caso ainda não exista.
    & $GhExe repo view $NomeCompleto *> $null
    $repoExiste = ($LASTEXITCODE -eq 0)
    if (-not $repoExiste) {
        Write-Host "Criando repositório público $NomeCompleto..." -ForegroundColor Cyan
        & $GhExe repo create $NomeCompleto --public --description $Descricao
        if ($LASTEXITCODE -ne 0) { Parar 'Falha ao criar o repositório no GitHub.' }
    } else {
        $repoPrivado = (& $GhExe api "repos/$NomeCompleto" --jq '.private' 2>$null | Out-String).Trim()
        if ($repoPrivado -eq 'true') {
            Write-Host 'O repositório existe como privado; a publicação solicitada exige torná-lo público.' -ForegroundColor Yellow
            & $GhExe repo edit $NomeCompleto --visibility public --accept-visibility-change-consequences
            if ($LASTEXITCODE -ne 0) { Parar 'Não foi possível tornar o repositório público.' }
        }
    }

    $origin = (& git remote get-url origin 2>$null | Out-String).Trim()
    if ($LASTEXITCODE -ne 0 -or -not $origin) {
        Executar-Git @('remote', 'add', 'origin', $UrlRemota)
    }

    # O repositório remoto deve estar vazio para o primeiro push automático.
    $remoteMain = (& git ls-remote --heads origin main 2>$null | Out-String).Trim()
    if ($LASTEXITCODE -ne 0) { Parar 'Não foi possível consultar a branch main remota.' }
    if ($remoteMain -and -not $repoExiste) { Parar 'A branch main remota já existe inesperadamente. Verifique o repositório antes de continuar.' }
    if ($remoteMain) {
        & git fetch origin main
        if ($LASTEXITCODE -ne 0) { Parar 'Falha ao buscar a branch main remota.' }
        $base = (& git merge-base HEAD origin/main 2>$null | Out-String).Trim()
        if (-not $base) { Parar 'O remoto já possui histórico independente. Não farei push forçado nem apagarei commits existentes.' }
    }
    Executar-Git @('push', '-u', 'origin', 'main')

    & $GhExe repo edit $NomeCompleto --description $Descricao --add-topic kotlin --add-topic compose-multiplatform --add-topic desktop-app --add-topic tormenta20 --add-topic rpg
    if ($LASTEXITCODE -ne 0) { Write-Host 'O código foi enviado; não foi possível aplicar todos os tópicos do repositório.' -ForegroundColor Yellow }

    # Usa o EXE existente; se não houver, gera um novo com o Gradle Wrapper.
    $PastaExe = Join-Path $Raiz 'desktop/build/compose/binaries/main/exe'
    $Exe = Get-ChildItem -Path $PastaExe -Filter 'Tormenta Livros-*.exe' -File -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $Exe) {
        Write-Host 'Instalador não encontrado. Gerando :desktop:packageExe...' -ForegroundColor Cyan
        & (Join-Path $Raiz 'gradlew.bat') -p $Raiz ':desktop:packageExe'
        if ($LASTEXITCODE -ne 0) { Parar 'O código foi enviado, mas a geração do EXE falhou. Corrija o erro e execute novamente.' }
        $Exe = Get-ChildItem -Path $PastaExe -Filter 'Tormenta Livros-*.exe' -File -ErrorAction SilentlyContinue |
            Sort-Object LastWriteTime -Descending | Select-Object -First 1
    }
    if (-not $Exe) { Parar 'O código foi enviado, mas nenhum instalador EXE foi encontrado após a compilação.' }

    $Notas = Join-Path $Raiz 'docs/RELEASE-NOTES-v1.0.0.md'
    if (-not (Test-Path $Notas)) { Parar 'O código foi enviado, mas faltou docs/RELEASE-NOTES-v1.0.0.md.' }

    & $GhExe release view $Tag --repo $NomeCompleto *> $null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "A Release $Tag já existe; atualizando o instalador anexado." -ForegroundColor Yellow
        & $GhExe release upload $Tag $Exe.FullName --repo $NomeCompleto --clobber
    } else {
        & $GhExe release create $Tag $Exe.FullName --repo $NomeCompleto --title "Tormenta Livros $Tag" --notes-file $Notas --target main
    }
    if ($LASTEXITCODE -ne 0) { Parar 'O código foi enviado, mas a criação/atualização da Release falhou. O script ficará disponível para nova tentativa.' }

    Write-Host "`nPUBLICAÇÃO CONCLUÍDA" -ForegroundColor Green
    Write-Host "Repositório: https://github.com/$NomeCompleto" -ForegroundColor Green
    Write-Host "Release: https://github.com/$NomeCompleto/releases/tag/$Tag" -ForegroundColor Green
    Write-Host 'A pasta Ferramentas-Publicacao será apagada automaticamente após o encerramento deste script.' -ForegroundColor Cyan
    & $GhExe repo view $NomeCompleto --web
    & $GhExe release view $Tag --repo $NomeCompleto --web

    Agendar-Limpeza $FerramentasDir
}
finally {
    Pop-Location
}

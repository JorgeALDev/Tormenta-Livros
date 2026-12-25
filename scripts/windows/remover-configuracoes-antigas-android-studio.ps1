$ErrorActionPreference = 'Stop'
$raiz = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path

Write-Host 'Este script remove somente as antigas configuracoes separadas de EXE/APK.' -ForegroundColor Cyan
Write-Host 'Os arquivos encontrados serao copiados para um backup fora do projeto.'

$pastasConfig = @(
    (Join-Path $raiz '.idea\runConfigurations'),
    (Join-Path $raiz '.run')
)
$padroesNome = @(
    '^Gerar_Instalador_EXE\.xml$',
    '^Gerar_APK_Android_Debug\.xml$',
    '^Gerar[_ ]?Instalador.*EXE.*\.(run\.xml|xml)$',
    '^Gerar[_ ]?APK.*Debug.*\.(run\.xml|xml)$'
)
$arquivos = @()
foreach ($pasta in $pastasConfig) {
    if (Test-Path -LiteralPath $pasta) {
        foreach ($arquivo in (Get-ChildItem -LiteralPath $pasta -File -ErrorAction SilentlyContinue)) {
            $nomeBate = $false
            foreach ($padrao in $padroesNome) {
                if ($arquivo.Name -match $padrao) { $nomeBate = $true; break }
            }
            $conteudoBate = $false
            if (-not $nomeBate -and $arquivo.Extension -eq '.xml') {
                $conteudo = Get-Content -LiteralPath $arquivo.FullName -Raw
                $conteudoBate = $conteudo -match 'name="Gerar instalador Windows \(EXE\)"|name="Gerar APK Android \(Debug\)"'
            }
            if ($nomeBate -or $conteudoBate) { $arquivos += $arquivo }
        }
    }
}

$scriptAntigo = @(
    (Join-Path $raiz 'scripts\windows\gerar-instalador-exe.bat'),
    (Join-Path $raiz 'scripts\windows\gerar-instalador-msi.bat')
) | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf }

if ($arquivos.Count -eq 0 -and $scriptAntigo.Count -eq 0) {
    Write-Host 'Nenhuma configuracao ou script antigo foi encontrado.' -ForegroundColor Yellow
    Write-Host 'A nova configuracao e: Gerar pacote completo.'
    exit 0
}

Write-Host "`nItens que serao removidos:" -ForegroundColor Yellow
$arquivos | ForEach-Object { Write-Host " - $($_.FullName)" }
$scriptAntigo | ForEach-Object { Write-Host " - $_" }
$confirmacao = Read-Host "Digite REMOVER para continuar"
if ($confirmacao -cne 'REMOVER') {
    Write-Host 'Cancelado. Nenhum arquivo foi alterado.' -ForegroundColor Yellow
    exit 0
}

$carimbo = Get-Date -Format 'yyyyMMdd-HHmmss'
$backup = Join-Path $env:USERPROFILE "Documents\Tormenta-Backup-RunConfigs-$carimbo"
New-Item -ItemType Directory -Path $backup -Force | Out-Null

foreach ($arquivo in $arquivos) {
    $destino = Join-Path $backup $arquivo.Name
    Copy-Item -LiteralPath $arquivo.FullName -Destination $destino -Force
    Remove-Item -LiteralPath $arquivo.FullName -Force
}
foreach ($arquivo in $scriptAntigo) {
    $item = Get-Item -LiteralPath $arquivo
    $destino = Join-Path $backup $item.Name
    Copy-Item -LiteralPath $item.FullName -Destination $destino -Force
    Remove-Item -LiteralPath $item.FullName -Force
}

Write-Host "`nLimpeza concluida. Backup salvo em: $backup" -ForegroundColor Green
Write-Host 'Agora sincronize o projeto no Android Studio.' -ForegroundColor Cyan
Write-Host 'Se alguma configuracao antiga continuar na lista de recentes, remova-a em Run > Edit Configurations.'

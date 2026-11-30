# ============================================================
# SAMI-UCE: arranque local en memoria (H2), sin PostgreSQL (requiere Java 17+ y los .jar compilados)
# Levanta: sami-sismos :8081, sami-usuarios :8082, frontend :5500
# Uso:    .\run-local.ps1          (arranca todo)
#         .\run-local.ps1 -Parar  (detiene los 3 procesos)
# ============================================================
param([switch]$Parar)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$run  = Join-Path $root ".run"
New-Item -ItemType Directory -Force -Path $run | Out-Null

# Acepta JAVA_HOME o cualquier java del PATH (el proyecto compila con Java 17).
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
    $Java = Join-Path $env:JAVA_HOME "bin\java.exe"
} else {
    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if (-not $javaCmd) { throw "No se encontró java.exe. Instala JDK 17+ o define JAVA_HOME." }
    $Java = $javaCmd.Source
}

$jars = @(
    "backend\sami-sismos\sami-sismos\target\sami-sismos-0.0.1-SNAPSHOT.jar",
    "backend\sami-usuarios\sami-usuarios\target\sami-usuarios-0.0.1-SNAPSHOT.jar"
)
foreach ($jar in $jars) {
    if (-not (Test-Path (Join-Path $root $jar))) {
        throw "Falta $jar. Compila primero: mvn -DskipTests package (en cada módulo)."
    }
}

if ($Parar) {
    foreach ($f in @("sismos", "usuarios", "web")) {
        $pidFile = Join-Path $run "$f.pid"
        if (Test-Path $pidFile) {
            $procId = [int](Get-Content $pidFile)
            if (Get-Process -Id $procId -ErrorAction SilentlyContinue) {
                Stop-Process -Id $procId -Force
                Write-Host "Detenido $f (PID $procId)"
            }
            Remove-Item $pidFile -Force
        }
    }
    return
}

# --- Variables H2 en memoria (modo PostgreSQL para SQL compatible) ---
$env:SPRING_DATASOURCE_URL            = "jdbc:h2:mem:sami_local;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
$env:SPRING_DATASOURCE_USERNAME       = "sa"
$env:SPRING_DATASOURCE_PASSWORD       = ""
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME = "org.h2.Driver"
# Secreto de desarrollo local: se genera aleatorio en cada arranque.
# En despliegue, inyectar SAMI_JWT_SECRET desde el gestor de secretos.
if (-not $env:SAMI_JWT_SECRET) {
    $bytes = New-Object byte[] 48
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:SAMI_JWT_SECRET = [Convert]::ToBase64String($bytes)
}

Start-Process -FilePath $Java -WorkingDirectory (Join-Path $root "backend\sami-sismos\sami-sismos") `
    -ArgumentList "-jar", "target\sami-sismos-0.0.1-SNAPSHOT.jar" `
    -RedirectStandardOutput (Join-Path $run "sismos.out.log") -RedirectStandardError (Join-Path $run "sismos.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "sismos.pid"); "sami-sismos  :8081 PID $($_.Id)" }

Start-Process -FilePath $Java -WorkingDirectory (Join-Path $root "backend\sami-usuarios\sami-usuarios") `
    -ArgumentList "-jar", "target\sami-usuarios-0.0.1-SNAPSHOT.jar" `
    -RedirectStandardOutput (Join-Path $run "usuarios.out.log") -RedirectStandardError (Join-Path $run "usuarios.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "usuarios.pid"); "sami-usuarios:8082 PID $($_.Id)" }

Start-Process -FilePath "python" -WorkingDirectory (Join-Path $root "frontend") `
    -ArgumentList "-m", "http.server", "5500", "--bind", "127.0.0.1", "--directory", (Join-Path $root "frontend") `
    -RedirectStandardOutput (Join-Path $run "web.out.log") -RedirectStandardError (Join-Path $run "web.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "web.pid"); "frontend     :5500 PID $($_.Id)" }

Write-Host ""
Write-Host "Paginas:  http://127.0.0.1:5500/auth.html  ->  http://127.0.0.1:5500/mapa-backend.html  ->  noticias.html"
Write-Host "Logs:     en $run  (*.out.log / *.err.log)"
Write-Host "Parar:    .\run-local.ps1 -Parar"

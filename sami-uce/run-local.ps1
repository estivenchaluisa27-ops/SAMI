# ============================================================
# SAMI-UCE: arranque local con H2 en archivo para usuarios (requiere Java 17+, Node.js 18+ y los .jar compilados)
# Levanta: sami-sismos :8081, sami-usuarios :8082, sami-familia-sos :8083,
#          sami-alertas :8084, sami-orion :8085 y frontend :5500
# Uso:    .\run-local.ps1          (arranca todo)
#         .\run-local.ps1 -Parar  (detiene los 6 procesos)
# ORION:  sin SAMI_ORION_API_KEY arranca en modo datos (USGS); con la clave,
#         añade respuestas de IA. La clave nunca se escribe en el repositorio.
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

# Servidor estático propio (serve.mjs): no depende del MIME de .js del registro
# de Windows, que en algunos equipos lo declara "text/plain" y bloquea los módulos.
$nodeCmd = Get-Command node -ErrorAction SilentlyContinue
if (-not $nodeCmd) { throw "No se encontró node.exe. Instala Node.js 18+ para servir el frontend." }
$Node = $nodeCmd.Source

$jars = @(
    "backend\sami-sismos\sami-sismos\target\sami-sismos-0.0.1-SNAPSHOT.jar",
    "backend\sami-usuarios\sami-usuarios\target\sami-usuarios-0.0.1-SNAPSHOT.jar",
    "backend\sami-familia-sos\sami-familia-sos\target\sami-familia-sos-0.0.1-SNAPSHOT.jar",
    "backend\sami-alertas\sami-alertas\target\sami-alertas-0.0.1-SNAPSHOT.jar",
    "backend\sami-orion\sami-orion\target\sami-orion-0.0.1-SNAPSHOT.jar"
)
if ($Parar) {
    foreach ($f in @("sismos", "usuarios", "familia", "alertas", "orion", "web")) {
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

foreach ($jar in $jars) {
    if (-not (Test-Path (Join-Path $root $jar))) {
        throw "Falta $jar. Compila primero: mvn -DskipTests package (en cada módulo)."
    }
}

# --- Secreto JWT persistente, fuera del repositorio ---
# Si SAMI_JWT_SECRET ya está en el entorno, tiene prioridad y no se toca el archivo.
$jwtFile = Join-Path $run "jwt.secret"
if (-not $env:SAMI_JWT_SECRET) {
    if (Test-Path $jwtFile) {
        $env:SAMI_JWT_SECRET = ([IO.File]::ReadAllText($jwtFile)).Trim()
    } else {
        $bytes = New-Object byte[] 48
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        $env:SAMI_JWT_SECRET = [Convert]::ToBase64String($bytes)
        [IO.File]::WriteAllText($jwtFile, $env:SAMI_JWT_SECRET)
    }
}

# Cuenta ADMINISTRADOR de demostración local. Solo se crea si no existe.
# En producción NO definir estas variables: la app no crea administradores sola.
if (-not $env:SAMI_DEMO_ADMIN_EMAIL) {
    $env:SAMI_DEMO_ADMIN_NOMBRE   = "Administrador SAMI"
    $env:SAMI_DEMO_ADMIN_EMAIL    = "admin@sami.test"
    $env:SAMI_DEMO_ADMIN_PASSWORD = "Admin123!"
}

# sami-usuarios usa SAMI_DB_URL (PostgreSQL) o, si no existe, H2 en archivo.
# Se arranca antes de exportar SPRING_DATASOURCE_* de los demás servicios para
# que esas variables no lo desvíen a la base en memoria.
New-Item -ItemType Directory -Force -Path (Join-Path $run "data") | Out-Null
foreach ($nombre in @("SPRING_DATASOURCE_URL", "SPRING_DATASOURCE_USERNAME",
                      "SPRING_DATASOURCE_PASSWORD", "SPRING_DATASOURCE_DRIVER_CLASS_NAME")) {
    Remove-Item "Env:$nombre" -ErrorAction SilentlyContinue
}
Start-Process -FilePath $Java -WorkingDirectory $root `
    -ArgumentList "-jar", "backend\sami-usuarios\sami-usuarios\target\sami-usuarios-0.0.1-SNAPSHOT.jar" `
    -RedirectStandardOutput (Join-Path $run "usuarios.out.log") -RedirectStandardError (Join-Path $run "usuarios.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "usuarios.pid"); "sami-usuarios:8082 PID $($_.Id)" }

# --- Demás servicios: H2 en memoria (modo PostgreSQL para SQL compatible) ---
$env:SPRING_DATASOURCE_URL            = "jdbc:h2:mem:sami_local;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
$env:SPRING_DATASOURCE_USERNAME       = "sa"
$env:SPRING_DATASOURCE_PASSWORD       = ""
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME = "org.h2.Driver"

Start-Process -FilePath $Java -WorkingDirectory (Join-Path $root "backend\sami-sismos\sami-sismos") `
    -ArgumentList "-jar", "target\sami-sismos-0.0.1-SNAPSHOT.jar" `
    -RedirectStandardOutput (Join-Path $run "sismos.out.log") -RedirectStandardError (Join-Path $run "sismos.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "sismos.pid"); "sami-sismos  :8081 PID $($_.Id)" }

Start-Process -FilePath $Java -WorkingDirectory (Join-Path $root "backend\sami-familia-sos\sami-familia-sos") `
    -ArgumentList "-jar", "target\sami-familia-sos-0.0.1-SNAPSHOT.jar" `
    -RedirectStandardOutput (Join-Path $run "familia.out.log") -RedirectStandardError (Join-Path $run "familia.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "familia.pid"); "sami-familia :8083 PID $($_.Id)" }

Start-Process -FilePath $Java -WorkingDirectory (Join-Path $root "backend\sami-alertas\sami-alertas") `
    -ArgumentList "-jar", "target\sami-alertas-0.0.1-SNAPSHOT.jar" `
    -RedirectStandardOutput (Join-Path $run "alertas.out.log") -RedirectStandardError (Join-Path $run "alertas.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "alertas.pid"); "sami-alertas :8084 PID $($_.Id)" }

# La clave de IA se hereda del entorno solo si existe; nunca se inventa ni se
# escribe en disco. Sin clave, ORION responde en modo datos.
if ($env:SAMI_ORION_API_KEY) {
    Write-Host "ORION: clave de IA detectada (modo ia disponible)."
} else {
    Write-Host "ORION: sin SAMI_ORION_API_KEY; arranca en modo datos."
}

Start-Process -FilePath $Java -WorkingDirectory (Join-Path $root "backend\sami-orion\sami-orion") `
    -ArgumentList "-jar", "target\sami-orion-0.0.1-SNAPSHOT.jar" `
    -RedirectStandardOutput (Join-Path $run "orion.out.log") -RedirectStandardError (Join-Path $run "orion.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "orion.pid"); "sami-orion   :8085 PID $($_.Id)" }

Start-Process -FilePath $Node -WorkingDirectory (Join-Path $root "frontend") `
    -ArgumentList "serve.mjs", "5500" `
    -RedirectStandardOutput (Join-Path $run "web.out.log") -RedirectStandardError (Join-Path $run "web.err.log") `
    -WindowStyle Hidden -PassThru | ForEach-Object { $_.Id | Set-Content (Join-Path $run "web.pid"); "frontend     :5500 PID $($_.Id)" }

Write-Host ""
Write-Host "Paginas:  http://127.0.0.1:5500/auth.html  ->  http://127.0.0.1:5500/mapa-backend.html"
Write-Host "Panel:    http://127.0.0.1:5500/admin.html  (solo ADMINISTRADOR)"
Write-Host "ORION:    http://127.0.0.1:5500/mapa-backend.html#orion  (datos USGS; IA si hay clave)"
Write-Host "Admin:    admin@sami.test / Admin123!  (cuenta local de demostracion)"
Write-Host "Logs:     en $run  (*.out.log / *.err.log)"
Write-Host "Parar:    .\run-local.ps1 -Parar"

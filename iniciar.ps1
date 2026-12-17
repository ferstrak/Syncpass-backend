# Inicia los cuatro servicios con la configuracion de application.yml.
$ErrorActionPreference = 'Stop'
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) { throw 'Instala Maven o inicia los proyectos desde tu IDE.' }
foreach ($servicio in @('ms-usuarios','ms-actividades','ms-asistencias','ms-encuestas')) {
    Start-Process -FilePath 'cmd.exe' -ArgumentList '/k','mvn spring-boot:run' -WorkingDirectory (Join-Path $PSScriptRoot $servicio)
}

param(
  [string]$Adb,
  [string]$Modo
)

function Obtener-IpCelular {
  $salida = & $Adb shell 'ip -f inet addr show wlan0' 2>$null | Out-String
  $m = [regex]::Match($salida, 'inet (\d+\.\d+\.\d+)\.(\d+)')
  if (-not $m.Success) { return $null }
  return @{ Red = $m.Groups[1].Value; Ip = ($m.Groups[1].Value + '.' + $m.Groups[2].Value) }
}

if ($Modo -eq 'ip') {
  $tel = Obtener-IpCelular
  if (-not $tel) {
    Write-Host '[ERROR] El celular no esta conectado a ningun wifi. Conectalo al mismo wifi que el PC.'
    exit 2
  }
  $pcs = Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -like ($tel.Red + '.*') }
  if (-not $pcs) {
    $todas = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' }).IPAddress -join ', '
    Write-Host ('[ERROR] El celular esta en la red ' + $tel.Red + '.x (IP ' + $tel.Ip + ') pero el PC no.')
    Write-Host ('        IPs del PC: ' + $todas)
    Write-Host '        Conecta el celular y el PC al mismo wifi.'
    exit 3
  }
  $ip = @($pcs)[0].IPAddress
  $f = Join-Path $PSScriptRoot 'local.properties'
  $lineas = @()
  if (Test-Path $f) { $lineas = @(Get-Content $f | Where-Object { $_ -notmatch '^backend\.host=' }) }
  $lineas += ('backend.host=' + $ip)
  Set-Content -Path $f -Value $lineas -Encoding ASCII
  Write-Host ('    Celular: ' + $tel.Ip + '   PC: ' + $ip)
  exit 0
}

if ($Modo -eq 'probar') {
  $f = Join-Path $PSScriptRoot 'local.properties'
  $ip = ((Get-Content $f) | Where-Object { $_ -match '^backend\.host=' }) -replace '^backend\.host=', ''
  foreach ($puerto in 8081, 8082) {
    $cmd = 'printf ''GET / HTTP/1.0\r\n\r\n'' | toybox nc -w 4 ' + $ip + ' ' + $puerto
    $r = & $Adb shell $cmd 2>&1 | Out-String
    if ($r -match 'not found|unknown command|applet') {
      Write-Host '    (Este celular no permite la prueba de conexion, sigo igual)'
      exit 0
    }
    if ($r -notmatch 'HTTP/') {
      Write-Host ('[ERROR] El celular NO llega al puerto ' + $puerto + ' del PC (' + $ip + ').')
      exit 4
    }
  }
  Write-Host '    El celular llega al backend por la red. Todo bien.'
  exit 0
}
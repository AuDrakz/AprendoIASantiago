@echo off
setlocal EnableExtensions
cd /d "%~dp0"
title Aprendo IA - Iniciar demo

echo ==========================================
echo   Aprendo IA Jugando en Santiago - DEMO
echo ==========================================
echo.

rem ---------- Detectar si hay permisos de administrador (opcional) ----------
fltmc >nul 2>&1
if errorlevel 1 (set "ESADMIN=0") else (set "ESADMIN=1")

rem ---------- JDK: hace falta javac, no basta un JRE ----------
set "JDKOK="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JDKOK=1"
if not defined JDKOK if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\javac.exe" (set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr" & set "JDKOK=1")
if not defined JDKOK for /d %%D in ("%ProgramFiles%\JetBrains\IntelliJ IDEA*") do if not defined JDKOK if exist "%%~D\jbr\bin\javac.exe" (set "JAVA_HOME=%%~D\jbr" & set "JDKOK=1")
if not defined JDKOK for /d %%D in ("%LOCALAPPDATA%\Programs\IntelliJ IDEA*") do if not defined JDKOK if exist "%%~D\jbr\bin\javac.exe" (set "JAVA_HOME=%%~D\jbr" & set "JDKOK=1")
if not defined JDKOK for /d %%D in ("%ProgramFiles%\Java\jdk*" "%ProgramFiles%\Eclipse Adoptium\jdk*" "%ProgramFiles%\Microsoft\jdk*" "%USERPROFILE%\.jdks\*" "%USERPROFILE%\.gradle\jdks\*") do if not defined JDKOK if exist "%%~D\bin\javac.exe" (set "JAVA_HOME=%%~D" & set "JDKOK=1")
if not defined JDKOK (
  echo [ERROR] No se encontro un JDK. Tienes solo un JRE, que no puede compilar.
  echo         Instala uno con este comando y vuelve a ejecutar:
  echo         winget install EclipseAdoptium.Temurin.21.JDK
  pause
  exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo     JDK: %JAVA_HOME%

rem ---------- Maven: PATH, portatil, IntelliJ, Android Studio o descarga ----------
set "MVN="
where mvn >nul 2>&1
if not errorlevel 1 set "MVN=mvn"
if not defined MVN if exist "%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd" set "MVN=%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd"
if not defined MVN for /d %%D in ("%ProgramFiles%\JetBrains\IntelliJ IDEA*") do if exist "%%D\plugins\maven\lib\maven3\bin\mvn.cmd" set "MVN=%%D\plugins\maven\lib\maven3\bin\mvn.cmd"
if not defined MVN for /d %%D in ("%LOCALAPPDATA%\Programs\IntelliJ IDEA*") do if exist "%%D\plugins\maven\lib\maven3\bin\mvn.cmd" set "MVN=%%D\plugins\maven\lib\maven3\bin\mvn.cmd"
if not defined MVN if exist "%ProgramFiles%\Android\Android Studio\plugins\maven\lib\maven3\bin\mvn.cmd" set "MVN=%ProgramFiles%\Android\Android Studio\plugins\maven\lib\maven3\bin\mvn.cmd"
if not defined MVN (
  echo     No hay Maven instalado. Descargando uno portatil, solo ocurre una vez...
  powershell -NoProfile -Command "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $z=Join-Path $env:TEMP 'maven.zip'; Invoke-WebRequest -UseBasicParsing 'https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip' -OutFile $z; Expand-Archive -Force $z '%~dp0.tools'"
  if exist "%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd" set "MVN=%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd"
)
if not defined MVN (
  echo [ERROR] No se pudo encontrar ni descargar Maven. Revisa tu conexion a internet.
  pause
  exit /b 1
)
echo     Maven: %MVN%

rem ---------- Descarga de librerias sin verificar certificado (evita errores PKIX/SSL) ----------
set "MAVEN_OPTS=-Daether.connector.https.securityMode=insecure -Dmaven.wagon.http.ssl.insecure=true -Dmaven.wagon.http.ssl.allowall=true"

rem ---------- adb ----------
set "ADB="
where adb >nul 2>&1
if not errorlevel 1 set "ADB=adb"
if not defined ADB if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not defined ADB (
  echo [ERROR] No se encontro adb. Instala Android Studio.
  pause
  exit /b 1
)

rem ---------- Firewall ----------
echo [1/6] Configurando el firewall...
if "%ESADMIN%"=="1" (
  netsh advfirewall firewall delete rule name="AprendoIA" >nul 2>&1
  netsh advfirewall firewall add rule name="AprendoIA" dir=in action=allow protocol=TCP localport=8080-8083,8761 profile=any >nul
  echo     Puertos abiertos.
) else (
  echo     Sin permisos de administrador. Si Windows pregunta por Java, marca redes privadas y publicas y pulsa Permitir acceso.
)

rem ---------- Celular por USB ----------
echo [2/6] Buscando el celular por USB...
"%ADB%" start-server >nul 2>&1
:buscar_celular
"%ADB%" devices | findstr /r "device$" >nul
if errorlevel 1 (
  echo.
  echo     No detecto el celular. Revisa que:
  echo       - el cable USB este conectado
  echo       - la Depuracion USB este activada
  echo       - hayas aceptado el aviso en la pantalla del celular
  echo.
  pause
  goto buscar_celular
)

rem ---------- IP automatica ----------
:detectar_ip
echo [3/6] Detectando la red del celular y del PC...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0red.ps1" -Adb "%ADB%" -Modo ip
if errorlevel 1 (
  echo.
  pause
  goto detectar_ip
)

rem ---------- Backend ----------
echo [4/6] Iniciando microservicios...
call :iniciar eureka-server 8761
call :esperar 8761
call :iniciar ms-puntos 8081
call :iniciar ms-jugadores 8082
call :iniciar ms-notificaciones 8083
call :iniciar api-gateway 8080
echo     Esperando a que respondan. La primera vez tarda por las descargas de Maven...
call :esperar 8081
if errorlevel 1 goto fallo_backend
call :esperar 8082
if errorlevel 1 goto fallo_backend
call :esperar 8083
if errorlevel 1 goto fallo_backend
call :esperar 8080
if errorlevel 1 goto fallo_backend
echo     Backend listo.

rem ---------- Prueba desde el celular ----------
:probar_red
echo [5/6] Probando la conexion desde el celular hacia el PC...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0red.ps1" -Adb "%ADB%" -Modo probar
if errorlevel 1 (
  echo.
  echo     Posibles causas: el firewall de Windows, el wifi que aisla los dispositivos entre si, o un antivirus.
  echo     Si salio la ventana del firewall, permite el acceso a Java. Tambien puedes probar con otro wifi.
  pause
  goto probar_red
)

rem ---------- App ----------
echo [6/6] Compilando e instalando la app. La primera vez tarda varios minutos...
call gradlew.bat installDebug
if errorlevel 1 (
  echo [ERROR] No se pudo compilar o instalar la app. Revisa el mensaje de arriba.
  pause
  exit /b 1
)
for %%P in (ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION CAMERA POST_NOTIFICATIONS ACCESS_LOCAL_NETWORK) do "%ADB%" shell pm grant com.aprendoiasantiago android.permission.%%P >nul 2>&1

"%ADB%" shell am start -n com.aprendoiasantiago/.MainActivity >nul
start "" chrome "http://localhost:8081/" 2>nul
if errorlevel 1 start "" "http://localhost:8081/"
where scrcpy >nul 2>&1
if not errorlevel 1 (
  start "" scrcpy --stay-awake
) else (
  echo     Tip: para ver el celular en la pantalla del PC ejecuta: winget install Genymobile.scrcpy
)

echo.
echo LISTO. Entra como Admin con clave 123.
echo Para cerrar todo ejecuta DETENER.bat
pause
exit /b 0

:iniciar
netstat -ano | findstr ":%2 " | findstr "LISTENING" >nul
if not errorlevel 1 (
  echo     %1 ya estaba corriendo en el puerto %2
  exit /b 0
)
start "%1" /D "%~dp0backend\%1" cmd /k ""%MVN%" spring-boot:run"
exit /b 0

:esperar
powershell -NoProfile -Command "$p=%1; for($i=0;$i -lt 120;$i++){ try{ $c=New-Object Net.Sockets.TcpClient; $c.Connect('127.0.0.1',$p); $c.Close(); exit 0 }catch{ Start-Sleep -Seconds 2 } }; exit 1"
exit /b %errorlevel%

:fallo_backend
echo.
echo [ERROR] Un microservicio no arranco. Mira las ventanas ms-puntos y ms-jugadores.
pause
exit /b 1
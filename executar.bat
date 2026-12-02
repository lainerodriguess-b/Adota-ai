@echo off
REM Compila e inicia o Adota Ai no Windows (clique duas vezes neste arquivo).
chcp 65001 > nul
cd /d "%~dp0"

if not exist lib\mysql-connector-j-*.jar (
    echo [ERRO] Falta o driver do MySQL na pasta lib.
    echo Baixe o "mysql-connector-j" ^(Platform Independent, .zip^) em https://dev.mysql.com/downloads/connector/j/
    echo e copie o arquivo mysql-connector-j-X.X.X.jar para a pasta lib.
    pause
    exit /b 1
)

echo Compilando...
javac -encoding UTF-8 -d out Codigo_Java\*.java
if errorlevel 1 (
    echo [ERRO] O Java nao compilou. Veja as mensagens acima.
    pause
    exit /b 1
)

java -Dstdout.encoding=UTF-8 -cp "out;lib/*" Servidor Codigo_Web
pause

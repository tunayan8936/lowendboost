@echo off
chcp 65001 >nul
echo === LowEnd Boost: dang build mod ===
where java >nul 2>nul
if errorlevel 1 (
  echo Chua cai Java. Hay cai JDK 21 tai https://adoptium.net roi chay lai file nay.
  pause
  exit /b 1
)
call gradlew.bat build
if errorlevel 1 (
  echo Build that bai. Hay chup man hinh loi o tren gui lai.
  pause
  exit /b 1
)
copy /Y build\libs\lowendboost-1.0.0.jar lowendboost-1.0.0.jar >nul
echo.
echo XONG! Copy file lowendboost-1.0.0.jar (nam canh file BUILD.bat) vao thu muc mods cua Minecraft.
pause

@echo off
echo ==========================================
echo  Starting Netra AI Engine on port 8000
echo ==========================================
start "Netra AI Engine" cmd /k "python real_ai_engine.py"

echo Waiting 15 seconds for AI engine to load model...
timeout /t 15 /nobreak

echo ==========================================
echo  Starting Netra Backend on port 8080
echo ==========================================
start "Netra Backend" cmd /k "cd netra-backend && mvnw.cmd spring-boot:run"

echo ==========================================
echo  Both services starting in new windows.
echo  Wait 30 seconds then test:
echo  http://localhost:8000/health
echo  http://localhost:8080/api/health
echo ==========================================
pause

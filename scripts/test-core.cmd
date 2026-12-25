@echo off
setlocal
cd /d "%~dp0.."
set OUT=%TEMP%\SignBridge-tests-%RANDOM%
mkdir "%OUT%"
set S=app\src\main\java\com\signbridge\isl
javac -d "%OUT%" "%S%\SignEngine.java" "%S%\AutoSignCapture.java" "%S%\VideoTestPlan.java" "%S%\DailyPhrases.java" "%S%\RecognitionGroups.java" tests\SignEngineTest.java tests\AutoSignCaptureTest.java tests\VideoTestPlanTest.java tests\DailyPhrasesTest.java tests\GuardedRecognitionTest.java
if errorlevel 1 goto failed
for %%T in (SignEngineTest AutoSignCaptureTest VideoTestPlanTest DailyPhrasesTest GuardedRecognitionTest) do (
 java -cp "%OUT%" %%T
 if errorlevel 1 goto failed
)
rmdir /s /q "%OUT%"
exit /b 0
:failed
rmdir /s /q "%OUT%"
exit /b 1

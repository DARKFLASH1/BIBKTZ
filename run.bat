@echo off
set JFX_PATH="C:\Program Files\Java\javafx-sdk-21.0.9\lib"
set BIN_PATH="bin"
set LIB_PATH="lib"

java --module-path "%BIN_PATH%;%JFX_PATH%;%LIB_PATH%" --add-modules javafx.controls,javafx.fxml -m Bibliotheques/application.Main
pause

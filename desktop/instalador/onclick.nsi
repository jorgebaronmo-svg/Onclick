Unicode true
!include "MUI2.nsh"
!include "FileFunc.nsh"
!define VER "2.0.0"
!define UK "Software\Microsoft\Windows\CurrentVersion\Uninstall\Onclick"
Name "Onclick"
OutFile "Onclick-Setup.exe"
InstallDir "$LOCALAPPDATA\Programs\Onclick"
InstallDirRegKey HKCU "Software\Onclick" "InstallDir"
RequestExecutionLevel user
SetCompressor /SOLID lzma
BrandingText "Onclick ${VER}"
VIProductVersion "2.0.0.0"
VIAddVersionKey /LANG=3082 "ProductName" "Onclick"
VIAddVersionKey /LANG=3082 "FileDescription" "Instalador de Onclick Escritorio"
VIAddVersionKey /LANG=3082 "FileVersion" "${VER}"
VIAddVersionKey /LANG=3082 "LegalCopyright" "Proyecto académico Onclick"
!define MUI_ICON "app\onclick.ico"
!define MUI_UNICON "app\onclick.ico"
!define MUI_ABORTWARNING
!define MUI_COMPONENTSPAGE_SMALLDESC
!define MUI_WELCOMEFINISHPAGE_BITMAP "side.bmp"
!define MUI_WELCOMEPAGE_TITLE "Bienvenido al instalador de Onclick"
!define MUI_WELCOMEPAGE_TEXT "Este asistente instalará Onclick, el sistema de reservas de canchas sintéticas, en tu computador.$\r$\n$\r$\nSe conecta por internet al mismo servidor de la web y la app móvil: no hay nada que configurar.$\r$\n$\r$\nNo necesitas permisos de administrador.$\r$\n$\r$\nHaz clic en Siguiente para continuar."
!define MUI_FINISHPAGE_RUN "$INSTDIR\Onclick.exe"
!define MUI_FINISHPAGE_RUN_TEXT "Abrir Onclick ahora"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "Spanish"
Section "Onclick (requerido)" S1
  SectionIn RO
  RMDir /r "$INSTDIR\_internal"
  SetOutPath "$INSTDIR"
  File /r "app\*.*"
  WriteUninstaller "$INSTDIR\Desinstalar.exe"
  WriteRegStr HKCU "Software\Onclick" "InstallDir" "$INSTDIR"
  WriteRegStr HKCU "${UK}" "DisplayName" "Onclick"
  WriteRegStr HKCU "${UK}" "DisplayVersion" "${VER}"
  WriteRegStr HKCU "${UK}" "Publisher" "Equipo Onclick"
  WriteRegStr HKCU "${UK}" "DisplayIcon" "$INSTDIR\Onclick.exe"
  WriteRegStr HKCU "${UK}" "UninstallString" '"$INSTDIR\Desinstalar.exe"'
  ${GetSize} "$INSTDIR" "/S=0K" $0 $1 $2
  WriteRegDWORD HKCU "${UK}" "EstimatedSize" $0
  CreateDirectory "$SMPROGRAMS\Onclick"
  CreateShortcut "$SMPROGRAMS\Onclick\Onclick.lnk" "$INSTDIR\Onclick.exe"
  CreateShortcut "$SMPROGRAMS\Onclick\Desinstalar Onclick.lnk" "$INSTDIR\Desinstalar.exe"
SectionEnd
Section "Acceso directo en el Escritorio" S2
  CreateShortcut "$DESKTOP\Onclick.lnk" "$INSTDIR\Onclick.exe"
SectionEnd
!insertmacro MUI_FUNCTION_DESCRIPTION_BEGIN
  !insertmacro MUI_DESCRIPTION_TEXT ${S1} "Aplicación de escritorio Onclick."
  !insertmacro MUI_DESCRIPTION_TEXT ${S2} "Crea un ícono de Onclick en el Escritorio."
!insertmacro MUI_FUNCTION_DESCRIPTION_END
Section "Uninstall"
  Delete "$DESKTOP\Onclick.lnk"
  RMDir /r "$SMPROGRAMS\Onclick"
  RMDir /r "$INSTDIR\_internal"
  Delete "$INSTDIR\Onclick.exe"
  Delete "$INSTDIR\onclick.ico"
  Delete "$INSTDIR\.env"
  Delete "$INSTDIR\Desinstalar.exe"
  RMDir "$INSTDIR"
  RMDir /r "$LOCALAPPDATA\Onclick"
  DeleteRegKey HKCU "${UK}"
  DeleteRegKey HKCU "Software\Onclick"
SectionEnd

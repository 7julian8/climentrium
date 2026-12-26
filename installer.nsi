!include "MUI2.nsh"
!define MUI_ICON "icon.ico"
Name "Climentrium"
OutFile "Climentrium-Setup.exe"
InstallDir "$LOCALAPPDATA\Programs\Climentrium"
RequestExecutionLevel user
SetCompressor /SOLID lzma
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"
Section
 SetOutPath "$INSTDIR\app"
 File /r "dist\*.*"
 SetOutPath "$INSTDIR\app"
 CreateShortcut "$SMPROGRAMS\Climentrium.lnk" "$INSTDIR\app\Climentrium.exe" "" "$INSTDIR\app\icon.ico"
 CreateShortcut "$DESKTOP\Climentrium.lnk" "$INSTDIR\app\Climentrium.exe" "" "$INSTDIR\app\icon.ico"
 WriteUninstaller "$INSTDIR\Uninstall.exe"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Climentrium" "DisplayName" "Climentrium"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Climentrium" "UninstallString" '"$INSTDIR\Uninstall.exe"'
SectionEnd
Section "Uninstall"
 RMDir /r "$INSTDIR\app"
 Delete "$INSTDIR\Uninstall.exe"
 RMDir "$INSTDIR"
 Delete "$SMPROGRAMS\Climentrium.lnk"
 Delete "$DESKTOP\Climentrium.lnk"
 DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Climentrium"
SectionEnd

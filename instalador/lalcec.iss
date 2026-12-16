; Instalador de LALCEC para Windows 7 (32 bits) y Windows 8.1 (32 o 64 bits).
; Se compila con Inno Setup (ISCC.exe). Normalmente lo compila el workflow de GitHub Actions
; (.github/workflows/instalador.yml); para hacerlo a mano ver instalador/LEEME.md.
;
; Espera esta carpeta preparada (relativa a este archivo):
;   dist\LALCEC.exe   (lo genera "mvn -P instalador package" con Launch4j)
;   dist\jre\...      (Java 8 JRE de 32 bits, Temurin, descomprimido)
;   dist\sql\*.sql    (scripts de la base, útiles en la PC servidor)
;
; NO contiene contraseñas: la conexión se configura al abrir el programa por primera vez.

#ifndef AppVersion
  #define AppVersion "1.1"
#endif

[Setup]
AppId={{8B6E1C1A-4C5B-4D36-9E0A-1A2B3C4D5E6F}
AppName=LALCEC
AppVersion={#AppVersion}
AppVerName=LALCEC {#AppVersion}
AppPublisher=LALCEC Olavarria
DefaultDirName={autopf}\LALCEC
DefaultGroupName=LALCEC
DisableProgramGroupPage=yes
OutputDir=salida
OutputBaseFilename=LALCEC-Setup-{#AppVersion}
Compression=lzma2
SolidCompression=yes
PrivilegesRequired=admin
WizardStyle=modern
UninstallDisplayIcon={app}\LALCEC.exe
; El programa y el JRE son de 32 bits: en Windows de 64 bits se instala en "Program Files (x86)".
ArchitecturesAllowed=x86compatible

[Languages]
Name: "es"; MessagesFile: "compiler:Languages\Spanish.isl"

[Tasks]
Name: "escritorio"; Description: "Crear un acceso directo en el escritorio"; GroupDescription: "Accesos directos:"
Name: "firewall"; Description: "Solo PC SERVIDOR: permitir conexiones a MySQL (puerto 3306) desde la red local"; GroupDescription: "PC servidor:"; Flags: unchecked

[Files]
Source: "dist\LALCEC.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "dist\jre\*"; DestDir: "{app}\jre"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "dist\sql\*.sql"; DestDir: "{app}\sql"; Flags: ignoreversion

[Icons]
Name: "{group}\LALCEC"; Filename: "{app}\LALCEC.exe"; WorkingDir: "{app}"
Name: "{group}\Configurar conexión (servidor o cliente)"; Filename: "{app}\LALCEC.exe"; Parameters: "--configurar"; WorkingDir: "{app}"
Name: "{group}\Carpeta de configuración y logs"; Filename: "{userappdata}\LALCEC"
Name: "{group}\Scripts SQL de la base"; Filename: "{app}\sql"
Name: "{group}\Desinstalar LALCEC"; Filename: "{uninstallexe}"
Name: "{autodesktop}\LALCEC"; Filename: "{app}\LALCEC.exe"; WorkingDir: "{app}"; Tasks: escritorio

[Run]
; Regla de firewall: solo acepta conexiones desde la subred local (no desde Internet).
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""LALCEC MySQL 3306"" dir=in action=allow protocol=TCP localport=3306 remoteip=localsubnet"; Flags: runhidden; Tasks: firewall; StatusMsg: "Configurando el Firewall de Windows..."
; Al terminar, abrir el programa: la primera vez pregunta si esta PC es servidor o cliente.
Filename: "{app}\LALCEC.exe"; Description: "Abrir LALCEC ahora (la primera vez pregunta si esta PC es servidor o cliente)"; Flags: nowait postinstall skipifsilent runasoriginaluser

[UninstallRun]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""LALCEC MySQL 3306"""; Flags: runhidden; RunOnceId: "QuitarReglaFirewall"

; La desinstalación NO borra %APPDATA%\LALCEC (db.properties y logs), para no perder la configuración.

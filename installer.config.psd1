# Edit ONLY this file when you reuse the kit for another JavaFX + Maven project.
@{
    AppName       = 'CUI Wah Study Hub'                       # shown in Start menu and installer
    SetupFileName = 'CUIWahStudyHub-Setup.exe'                # final file written to dist\
    Vendor        = 'CUI Wah'
    Description   = 'Study hub for COMSATS Wah Campus students and teachers'
    MainClass     = 'pk.edu.cui.wah.studyhub.app.Launcher'    # class that has main()
    AppVersion    = ''                                        # empty = read <version> from pom.xml
    UpgradeUuid   = '5b0f6a1e-2c7d-4e93-9a58-7d1e4c3b2f10'    # NEW random GUID per app, never change it later
    Icon          = 'packaging\app.ico'                       # optional, skipped if the file is missing
    ExtraFolders  = @('assets', 'seed')                      # copied next to the installed exe (missing folders are skipped)
    JavaOptions   = @('-Dfile.encoding=UTF-8')
    # JDK modules put in the bundled runtime. Names missing from your JDK are skipped automatically.
    Modules       = @('java.desktop','java.logging','java.prefs','java.xml','java.sql',
                      'java.naming','java.net.http','jdk.unsupported','jdk.xml.dom','jdk.crypto.ec')
    PerUserInstall = $true                                    # no admin rights needed
    MinJdk        = 23                                        # JavaFX 25 needs JDK 23+; lower this if your JavaFX is older
}

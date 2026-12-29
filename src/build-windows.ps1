$ErrorActionPreference='Stop'
Set-Location (Split-Path $PSScriptRoot)
New-Item -ItemType Directory -Force build,dist | Out-Null
$compiler="$env:windir\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
$opts=@('/nologo','/optimize+','/platform:x64','/codepage:65001','/resource:src\Window.xaml,Window.xaml','/resource:src\relay.png,relay.png','/win32icon:src\relay.ico','/r:System.Xaml.dll')
foreach($ref in @('PresentationCore','PresentationFramework','WindowsBase')){$opts+="/r:$env:windir\Microsoft.NET\Framework64\v4.0.30319\WPF\$ref.dll"}
& $compiler @opts /target:exe /define:TEST /out:build\Test.exe src\Windows.cs
if ($LASTEXITCODE -ne 0){throw "Test build failed"}
if($env:EVPN_RUN_TESTS -eq "1"){ & .\build\Test.exe }
if ($LASTEXITCODE -ne 0){throw "Window test failed"}
& $compiler @opts /target:winexe /out:dist\E-VPN-Windows.exe src\Windows.cs
if ($LASTEXITCODE -ne 0){throw "Windows build failed"}

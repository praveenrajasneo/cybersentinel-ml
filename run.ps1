param([Parameter(Position=0)][ValidateSet('test','evaluate','serve','predict')][string]$Command = 'evaluate', [Parameter(ValueFromRemainingArguments=$true)][string[]]$AppArgs)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    New-Item -ItemType Directory -Force build/classes | Out-Null
    $sources = @(Get-ChildItem src/main/java,src/test/java -Recurse -Filter *.java | ForEach-Object FullName)
    & javac --release 21 -encoding UTF-8 -d build/classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
    if ($Command -eq 'test') { & java -cp build/classes io.github.praveenrajasneo.cybersentinel.TestSuite $PSScriptRoot }
    else { & java -cp build/classes io.github.praveenrajasneo.cybersentinel.Main $Command @AppArgs }
    if ($LASTEXITCODE -ne 0) { throw 'Command failed.' }
} finally { Pop-Location }

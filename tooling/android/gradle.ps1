[CmdletBinding()]
param([Parameter(ValueFromRemainingArguments=$true)][string[]]$GradleArguments)
$ErrorActionPreference='Stop'
$sourceRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$buildRoot=$sourceRoot
if($sourceRoot -match '[^\x00-\x7F]') {
  $digest=[Convert]::ToHexString([Security.Cryptography.SHA256]::HashData([Text.Encoding]::UTF8.GetBytes($sourceRoot))).Substring(0,12)
  $aliasRoot=Join-Path ([IO.Path]::GetTempPath()) ('geori-'+$digest)
  if($aliasRoot -match '[^\x00-\x7F]'){throw 'Use an ASCII build path for Gradle on Windows.'}
  if(Test-Path -LiteralPath $aliasRoot){
    $entry=Get-Item -LiteralPath $aliasRoot
    if($entry.LinkType -ne 'Junction' -or [IO.Path]::GetFullPath($entry.Target) -ne $sourceRoot){throw 'Build alias points elsewhere; refusing to replace it.'}
  }else{New-Item -ItemType Junction -Path $aliasRoot -Value $sourceRoot | Out-Null}
  $buildRoot=$aliasRoot
}
& (Join-Path $buildRoot 'gradlew.bat') -p $buildRoot @GradleArguments
exit $LASTEXITCODE

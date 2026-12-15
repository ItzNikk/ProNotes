$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$scene = Join-Path $root 'rive/sprout'
$raw = Join-Path $root 'app/src/main/res/raw'
$cli = (Get-Command rive -CommandType Application).Source
& $cli $scene --verify
if ($LASTEXITCODE) { throw 'Sprout did not pass Rive verification.' }
& $cli $scene --publish
if ($LASTEXITCODE) { throw 'Export failed. Check rive login and the CLI output.' }
$asset = Get-Item -LiteralPath (Join-Path $scene 'build/sprout.riv')
if (!$asset.Length) { throw 'Empty Rive export.' }
New-Item -ItemType Directory -Force -Path $raw | Out-Null
Copy-Item -LiteralPath $asset.FullName -Destination $raw

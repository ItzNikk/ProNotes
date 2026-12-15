param([switch]$Push)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$scene = Join-Path $root 'rive/sprout'
$raw = Join-Path $root 'app/src/main/res/raw'
$command = Get-Command rive -CommandType Application -ErrorAction SilentlyContinue
$cli = if ($command) { $command.Source } else { 'C:\workspace\rive-cli\rive.exe' }
if (!(Test-Path -LiteralPath $cli)) { throw 'Install the Windows CLI from https://rive.app/cli first.' }
& $cli $scene --verify
if ($LASTEXITCODE) { throw 'Sprout did not pass Rive verification.' }
if ($Push) {
    & $cli login
    if ($LASTEXITCODE) { throw 'Sign-in failed. No project was uploaded.' }
    # The Rive picker lets the owner choose their workspace and project.
    & $cli push $scene --name="ProNotes library pets"
    if ($LASTEXITCODE) { throw 'Rive did not confirm the upload.' }
}
# Local signed Android export. This does not publish a public web page.
& $cli $scene --publish=local
if ($LASTEXITCODE) { throw 'Export failed. Check rive login and the CLI output.' }
$asset = Get-Item -LiteralPath (Join-Path $scene 'build/sprout.riv')
if (!$asset.Length) { throw 'Empty Rive export.' }
New-Item -ItemType Directory -Force -Path $raw | Out-Null
Copy-Item -LiteralPath $asset.FullName -Destination $raw

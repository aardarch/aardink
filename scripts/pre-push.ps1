#!/usr/bin/env pwsh
#Requires -Version 7.0
<#
.SYNOPSIS
    Pre-push verification script for Aardink.
    Mirrors the CI pipeline checks so issues are caught locally before push.

.DESCRIPTION
    Runs secret scan, license headers, formatting, lint, unit tests (JVM + wasmJs),
    and (optionally) the sample app build and consumer smoke test.
    Autofixes (Spotless) are applied by default. Use -NoFix to run check-only.
    Use -SkipBuild to skip the sample APK build (faster iteration).
    Use -SkipTests to skip unit tests.
    Use -SkipWasm to skip the wasmJs browser tests, which need a local Chrome
    (Karma finds it via CHROME_BIN, or on PATH).

.EXAMPLE
    .\scripts\pre-push.ps1
    .\scripts\pre-push.ps1 -NoFix
    .\scripts\pre-push.ps1 -SkipBuild -SkipTests
#>
param(
    [switch]$NoFix,
    [switch]$SkipBuild,
    [switch]$SkipTests,
    [switch]$SkipWasm
)

# VS Code's Run button dot-sources the file. Dot-sourced, `exit` would close the terminal and
# StrictMode, $ErrorActionPreference and the helper functions would leak into the session, so
# run again in a child scope, where `exit` ends only the script and sets $LASTEXITCODE.
if ($MyInvocation.InvocationName -eq '.') {
    & $PSCommandPath @PSBoundParameters
    return
}

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Continue'

# ── Resolve paths ───────────────────────────────────────────────────
$ProjectRoot = Split-Path -Parent $PSScriptRoot
$Gradlew = Join-Path $ProjectRoot 'gradlew.bat'

if (-not (Test-Path $Gradlew)) {
    Write-Error "gradlew.bat not found at $Gradlew - run this script from the aardink repo root."
    exit 1
}

Push-Location $ProjectRoot
# As CI: every Kotlin warning is an error, and Dokka fails on an unresolved link (build.gradle.kts).
$PreviousWerror = $env:AARDINK_WERROR
$env:AARDINK_WERROR = 'true'
try {

    # ── Colour helpers ──────────────────────────────────────────────────
    function Write-Step { param([string]$Msg) Write-Host "`n==> $Msg" -ForegroundColor Cyan }
    function Write-Pass { param([string]$Msg) Write-Host "    PASS  $Msg" -ForegroundColor Green }
    function Write-Warn { param([string]$Msg) Write-Host "    WARN  $Msg" -ForegroundColor Yellow }
    function Write-Fail { param([string]$Msg) Write-Host "    FAIL  $Msg" -ForegroundColor Red }

    # ── Track results ───────────────────────────────────────────────────
    $Results = [ordered]@{}
    $Failures = 0

    function Invoke-Check {
        param(
            [string]$Name,
            [scriptblock]$Action
        )
        Write-Step $Name
        $global:LASTEXITCODE = 0
        try {
            & $Action
            if ($LASTEXITCODE -and $LASTEXITCODE -ne 0) { throw "Exit code $LASTEXITCODE" }
            Write-Pass $Name
            $Results[$Name] = 'PASS'
        }
        catch {
            Write-Fail "$Name - $_"
            $Results[$Name] = 'FAIL'
            $script:Failures++
        }
    }

    # ── 1. Secret / credential scan ────────────────────────────────────
    Invoke-Check 'Secret scan' {
        $Patterns = @(
            '(?i)SIGNING_STORE_PASSWORD\s*=\s*\S+',
            '(?i)SIGNING_KEY_PASSWORD\s*=\s*\S+',
            # The optional quote after the name lets a JSON key ("api_key": "...") match too.
            '(?i)api[_-]?key["\x27]?\s*[:=]\s*["\x27][A-Za-z0-9]{16,}',
            '(?i)client[_-]?secret["\x27]?\s*[:=]\s*["\x27]\S+',
            '(?i)mavenCentralPassword\s*=\s*\S+',
            '(?i)signingInMemoryKeyPassword\s*=\s*\S+'
        )

        # The files a push could carry: tracked plus untracked-but-not-ignored. Walking the disk
        # instead would descend into tools/vite-smoke/node_modules, whose pnpm store holds
        # dangling links for other platforms' optional packages; .gitignore already covers
        # build/, .gradle/, .kotlin/, local.properties and keystore.properties.
        $Extensions = '.kt', '.kts', '.properties', '.xml', '.json', '.toml'
        $Files = git -C $ProjectRoot ls-files --cached --others --exclude-standard |
            Where-Object { $Extensions -contains [System.IO.Path]::GetExtension($_) } |
            ForEach-Object { Join-Path $ProjectRoot $_ } |
            Where-Object { Test-Path -LiteralPath $_ -PathType Leaf }
        if ($LASTEXITCODE -ne 0) { throw 'git ls-files failed' }

        $Hits = @()
        foreach ($Pattern in $Patterns) {
            $Found = if ($Files) { Select-String -LiteralPath $Files -Pattern $Pattern -List }
            if ($Found) { $Hits += $Found }
        }

        if ($Hits.Count -gt 0) {
            $Hits | ForEach-Object { Write-Warn "  Possible secret: $($_.Path):$($_.LineNumber)" }
            throw "$($Hits.Count) potential secret(s) found - review before pushing."
        }
    }

    # ── 2. License header check (Apache 2.0 on every Kotlin source) ────
    Invoke-Check 'Apache 2.0 license headers' {
        $SourceRoots = @(
            (Join-Path $ProjectRoot 'editor' 'src'),
            (Join-Path $ProjectRoot 'languages' 'src'),
            (Join-Path $ProjectRoot 'languages-lsp' 'src'),
            (Join-Path $ProjectRoot 'editor-web' 'src'),
            (Join-Path $ProjectRoot 'sample-desktop' 'src'),
            (Join-Path $ProjectRoot 'sample-web' 'src'),
            (Join-Path $ProjectRoot 'sample' 'src'),
            (Join-Path $ProjectRoot 'sample-benchmark' 'src'),
            (Join-Path $ProjectRoot 'tools' 'consumer-smoke' 'src')
        )
        $Sources = $SourceRoots |
            Where-Object { Test-Path $_ } |
            ForEach-Object { Get-ChildItem -Path $_ -Recurse -Include '*.kt' -ErrorAction SilentlyContinue }
        $Missing = @()
        foreach ($File in $Sources) {
            $Head = Get-Content $File.FullName -TotalCount 20 -ErrorAction SilentlyContinue
            if (-not ($Head -match 'Apache License' -or $Head -match 'Licensed under the Apache')) {
                $Missing += $File.FullName.Substring($ProjectRoot.Length + 1)
            }
        }
        if ($Missing.Count -gt 0) {
            $Missing | ForEach-Object { Write-Warn "  Missing Apache header: $_" }
            throw "$($Missing.Count) source file(s) missing the Apache 2.0 license header."
        }
    }

    # ── 3. Spotless (format check or auto-fix) ─────────────────────────
    # Every published library, in one place so a new module only needs adding here.
    $Libs = @(':editor', ':languages', ':languages-lsp')
    # wasmJs-only libraries: no JVM target, so they join the Spotless and browser-test steps
    # but not the JVM one.
    $WebLibs = @(':editor-web')
    $SpotlessModules = $Libs + $WebLibs + ':sample' + ':sample-web' + ':sample-benchmark'
    $SpotlessTasks = if ($NoFix) {
        $SpotlessModules | ForEach-Object { "${_}:spotlessCheck" }
    } else {
        $SpotlessModules | ForEach-Object { "${_}:spotlessApply" }
    }
    $SpotlessLabel = if ($NoFix) { 'Spotless check' } else { 'Spotless apply (auto-fix)' }

    Invoke-Check $SpotlessLabel {
        & $Gradlew @SpotlessTasks --quiet 2>&1 | Out-Host
        if ($LASTEXITCODE -ne 0) { throw 'Spotless failed' }
    }

    # ── 4. Android Lint ─────────────────────────────────────────────────
    # :sample only. com.android.kotlin.multiplatform.library registers no `lint` task, so the
    # three libraries have no lint to run (verified with `gradlew :editor:tasks --all`).
    Invoke-Check 'Android lint' {
        & $Gradlew ':sample:lintDebug' --quiet 2>&1 | Out-Host
        if ($LASTEXITCODE -ne 0) { throw 'Lint failed' }
    }

    # ── 5. Unit tests ───────────────────────────────────────────────────
    Invoke-Check 'ABI check' {
        & $Gradlew 'checkAbiAll' --quiet 2>&1 | Out-Host
        if ($LASTEXITCODE -ne 0) { throw 'Public ABI differs from the committed dumps - run `gradlew updateAbiAll` and review the diff' }
    }

    # Needs node and the release tags; the tags come with a full clone or `git fetch --tags`.
    Invoke-Check 'ABI check against the last release' {
        node --test tools/abi/check-release.test.mjs 2>&1 | Out-Host
        if ($LASTEXITCODE -ne 0) { throw 'The release check itself fails its tests' }
        node tools/abi/check-release.mjs 2>&1 | Out-Host
        if ($LASTEXITCODE -ne 0) { throw 'A stable symbol changed without a minor of deprecation - see docs/API_STABILITY.md' }
    }

    Invoke-Check 'API docs (Dokka)' {
        & $Gradlew 'dokkaAll' --quiet 2>&1 | Out-Host
        if ($LASTEXITCODE -ne 0) { throw 'Dokka failed - an unresolved KDoc link is an error' }
    }

    # `jvmTest`, not `test`: a KMP module has no aggregate `test` task. The full aggregate is
    # `allTests`, but that also pulls in the browser run, which is gated separately below.
    if (-not $SkipTests) {
        Invoke-Check 'Unit tests (JVM)' {
            $Tasks = $Libs | ForEach-Object { "${_}:jvmTest" }
            & $Gradlew @Tasks --quiet 2>&1 | Out-Host
            if ($LASTEXITCODE -ne 0) { throw 'JVM tests failed' }
        }

        if (-not $SkipWasm) {
            Invoke-Check 'Unit tests (wasmJs browser)' {
                $Tasks = ($Libs + $WebLibs) | ForEach-Object { "${_}:wasmJsBrowserTest" }
                & $Gradlew @Tasks --quiet 2>&1 | Out-Host
                if ($LASTEXITCODE -ne 0) { throw 'wasmJs browser tests failed (is Chrome installed? set CHROME_BIN)' }
            }

            # The npm package in a real Vite app, in headless Chrome. Needs pnpm on PATH.
            Invoke-Check 'Web npm package + Vite smoke test' {
                # Each sub-step says what it is starting, with the time since the check began: the
                # package build alone runs for minutes, and a hang should show where it stopped.
                $Clock = [System.Diagnostics.Stopwatch]::StartNew()
                function Write-Sub { param([string]$Msg) Write-Host ('    ..    [{0,4}s] {1}' -f [int]$Clock.Elapsed.TotalSeconds, $Msg) -ForegroundColor DarkGray }

                # pnpm 11+ puts its shims in $PNPM_HOME\bin; a shell started before that folder
                # joined PATH can't see them, so look there before giving up.
                if (-not (Get-Command pnpm -ErrorAction SilentlyContinue) -and $env:PNPM_HOME) {
                    $PnpmBin = Join-Path $env:PNPM_HOME 'bin'
                    if (Test-Path $PnpmBin) { $env:Path = "$PnpmBin$([System.IO.Path]::PathSeparator)$env:Path" }
                }
                if (-not (Get-Command pnpm -ErrorAction SilentlyContinue)) {
                    throw 'pnpm not found on PATH or in $PNPM_HOME\bin - install pnpm 12 (https://pnpm.io/installation)'
                }
                # Not --quiet: the production wasm build and its binaryen pass take minutes, and the
                # task lines are the only sign of progress.
                Write-Sub 'Building the npm package (production wasm + binaryen, minutes when cold)'
                & $Gradlew ':sample-web:npmPackage' ':sample-web:verifyExportsMatchTemplate' --console=plain 2>&1 | Out-Host
                if ($LASTEXITCODE -ne 0) { throw 'Building the npm package failed' }
                Push-Location (Join-Path $ProjectRoot 'tools' 'vite-smoke')
                try {
                    # --force: the package is a file: dependency, copied at install time, so a
                    # plain install would keep testing the previous build. Out-Host only shows whole
                    # lines, so a prompt would wait unseen: never ask to purge node_modules.
                    Write-Sub 'pnpm install'
                    pnpm install --force --frozen-lockfile --reporter=append-only --config.confirm-modules-purge=false 2>&1 | Out-Host
                    if ($LASTEXITCODE -ne 0) { throw 'pnpm install failed (is pnpm installed?)' }
                    Write-Sub 'Loader test, vite build and the headless Chrome run'
                    pnpm smoke 2>&1 | Out-Host
                    if ($LASTEXITCODE -ne 0) { throw 'Vite smoke test failed - see tools/vite-smoke/dist/smoke.png' }
                    # The two .wasm files against their recorded gzipped sizes plus 2%.
                    Write-Sub 'Bundle size ceiling'
                    node bundle-size.mjs 2>&1 | Out-Host
                    if ($LASTEXITCODE -ne 0) { throw 'The wasm bundle grew past its ceiling - see tools/vite-smoke/bundle-size.mjs' }
                    # The file list npm would publish; CI and the release job also run publint and
                    # arethetypeswrong, which need a network fetch this script avoids.
                    Write-Sub 'npm pack --dry-run'
                    Push-Location (Join-Path $ProjectRoot 'sample-web' 'build' 'npm')
                    try {
                        npm pack --dry-run 2>&1 | Out-Host
                        if ($LASTEXITCODE -ne 0) { throw 'npm pack --dry-run failed for sample-web/build/npm' }
                    } finally {
                        Pop-Location
                    }
                } finally {
                    Pop-Location
                }
            }
        }
    }

    # ── 6. Sample app build (sanity check) ─────────────────────────────
    if (-not $SkipBuild) {
        Invoke-Check 'Build sample app (debug)' {
            & $Gradlew ':sample:assembleDebug' --quiet 2>&1 | Out-Host
            if ($LASTEXITCODE -ne 0) { throw 'Sample build failed' }
        }

        # Roborazzi in verify mode - the Android zero-regression gate every migration PR is
        # measured against. Nothing else in this script would notice a pixel change.
        Invoke-Check 'Screenshot regression (Roborazzi verify)' {
            & $Gradlew ':sample:verifyRoborazziDebug' --quiet 2>&1 | Out-Host
            if ($LASTEXITCODE -ne 0) { throw 'Screenshot verification failed - see sample/build/outputs/roborazzi/' }
        }
    }

    # ── 7. Local Maven publish + consumer smoke test ───────────────────
    if (-not $SkipBuild) {
        Invoke-Check 'Publish to mavenLocal + consumer smoke test' {
            & (Join-Path $PSScriptRoot 'verify-consumer.ps1')
            if ($LASTEXITCODE -ne 0) { throw 'verify-consumer.ps1 failed' }
        }
    }

    # ── Summary ─────────────────────────────────────────────────────────
    Write-Host "`n" -NoNewline
    Write-Host ('=' * 50) -ForegroundColor DarkGray
    Write-Host '  Pre-push results' -ForegroundColor Cyan
    Write-Host ('=' * 50) -ForegroundColor DarkGray

    foreach ($Entry in $Results.GetEnumerator()) {
        $Colour = if ($Entry.Value -eq 'PASS') { 'Green' } else { 'Red' }
        Write-Host "  [$($Entry.Value)]  $($Entry.Key)" -ForegroundColor $Colour
    }

    Write-Host ('=' * 50) -ForegroundColor DarkGray

    if ($Failures -gt 0) {
        Write-Host "`n  $Failures check(s) failed. Fix issues before pushing.`n" -ForegroundColor Red
        exit 1
    }
    else {
        Write-Host "`n  All checks passed. Safe to push.`n" -ForegroundColor Green
        exit 0
    }

}
finally {
    $env:AARDINK_WERROR = $PreviousWerror
    Pop-Location
}

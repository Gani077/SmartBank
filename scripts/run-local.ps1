param([switch]$ReuseFrontend)
# One command from the project root. Reuses the already-created MySQL database.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if (-not $env:SMARTBANK_DB_PASSWORD) {
  $secret = Read-Host 'SmartBank app-user MySQL password' -AsSecureString
  $env:SMARTBANK_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
  Remove-Variable secret
}
if (-not $env:SMARTBANK_JWT_SECRET) {
  $key = New-Object byte[] 32
  $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
  $rng.GetBytes($key); $rng.Dispose()
  $env:SMARTBANK_JWT_SECRET = [Convert]::ToBase64String($key)
  [Array]::Clear($key,0,$key.Length); Remove-Variable key,rng
}
# Validate optional admin credentials before doing any build work.
# Administrator provisioning belongs to application startup, not the test run.
if (-not $env:SMARTBANK_ADMIN_EMAIL -and -not $env:SMARTBANK_ADMIN_PASSWORD) {
  $email = Read-Host 'Optional NEW admin demo email (Enter to skip)'
  if ($email.Trim()) {
    $env:SMARTBANK_ADMIN_EMAIL = $email.Trim()
    do {
      $admin = Read-Host 'Private admin password (16-72 ASCII characters)' -AsSecureString
      $adminText = [System.Net.NetworkCredential]::new('', $admin).Password
      $admin.Dispose()
      Remove-Variable admin
      if ($adminText -cmatch '^[!-~]{16,72}$') { break }
      Write-Host 'Use 16-72 printable ASCII characters without spaces. Try again.'
    } while ($true)
    $env:SMARTBANK_ADMIN_PASSWORD = $adminText
    Remove-Variable adminText
  }
  Remove-Variable email
}
if ($env:SMARTBANK_ADMIN_EMAIL -or $env:SMARTBANK_ADMIN_PASSWORD) {
  if ($env:SMARTBANK_ADMIN_EMAIL -notmatch '^[^@\s]+@[^@\s]+\.[^@\s]+$' -or
      $env:SMARTBANK_ADMIN_EMAIL.Length -gt 150 -or
      $env:SMARTBANK_ADMIN_PASSWORD -cnotmatch '^[!-~]{16,72}$') {
    throw 'Invalid admin configuration. Use a valid email and 16-72 printable ASCII password characters without spaces.'
  }
}
# Existing machine stays on MySQL even if cloud variables were used in another terminal.
$env:SMARTBANK_DB_URL = 'jdbc:mysql://localhost:3306/smartbank_db?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true'
$env:SMARTBANK_DB_USER = 'smartbank_user'
$env:SMARTBANK_MIGRATION_LOCATIONS = 'classpath:db/migration'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:SERVER_PORT = '8080'
$env:PORT = '8080'
Push-Location (Join-Path $root 'frontend')
try {
  if ($ReuseFrontend) {
    if (-not (Test-Path 'dist/index.html') -or -not (Test-Path 'dist/assets')) {
      throw 'Previous frontend build is missing. Run again without -ReuseFrontend.'
    }
    Write-Host 'Reusing the previously built frontend.'
  } else {
    if (Test-Path package-lock.json) { npm.cmd ci } else { npm.cmd install }
    if ($LASTEXITCODE -ne 0) { throw 'npm install failed' }
    npm.cmd test; if ($LASTEXITCODE -ne 0) { throw 'Frontend tests failed' }
    npm.cmd run build; if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed' }
  }
  $static = Join-Path $root 'backend\src\main\resources\static'
  if (Test-Path $static) { Remove-Item $static -Recurse -Force }
  New-Item -ItemType Directory -Path $static | Out-Null
  Copy-Item 'dist\*' $static -Recurse
} finally { Pop-Location }
Push-Location (Join-Path $root 'backend')
try {
  $adminEmail = $env:SMARTBANK_ADMIN_EMAIL
  $adminPassword = $env:SMARTBANK_ADMIN_PASSWORD
  try {
    Remove-Item Env:SMARTBANK_ADMIN_EMAIL,Env:SMARTBANK_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    mvn.cmd -ntp clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Maven build/tests failed' }
  } finally {
    if ($adminEmail) { $env:SMARTBANK_ADMIN_EMAIL = $adminEmail }
    if ($adminPassword) { $env:SMARTBANK_ADMIN_PASSWORD = $adminPassword }
    Remove-Variable adminEmail,adminPassword
  }
  Write-Host 'Open http://127.0.0.1:8080 after Spring Boot starts.'
  java -jar 'target\smartbank-backend-1.0.0-SNAPSHOT.jar'
  if ($LASTEXITCODE -ne 0) { throw 'SmartBank application exited with an error' }
} finally { Pop-Location }

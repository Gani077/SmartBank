# Publish SmartBank — GitHub and free hosting

## 1. One local verification

1. Stop any old Spring Boot process (Ctrl+C). Keep the MySQL84 service running. Extract the complete release into `G:\SmartBank`; choose Replace for the existing files. Back up the old source before extraction if desired; the database is independent and is not touched by extraction. Keep Docker closed for the local run.
2. In PowerShell:
   ```powershell
   Set-Location 'G:\SmartBank'
   powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\run-local.ps1
   ```
   The script asks for the **existing smartbank_user password**, if needed, and makes a fresh JWT secret if needed. The optional admin prompt accepts a new fictional admin email (not an existing customer) and a private 16–72 byte password. Skip the admin prompt if you do not need an admin locally. These environment values exist only in the script's process; you may be prompted on future launches. Do not paste credentials into chat.
3. The expected results are 3 passing frontend utility tests, successful TypeScript/Vite build, 25 passing backend tests and `BUILD SUCCESS`. Wait for `Started SmartBankApplication`; open `http://127.0.0.1:8080`. Sign in with your existing **demo** customer; verify the dashboard, history and one benign new simulated operation, if desired. Sign in with your optional admin and inspect the accounts and audit pages. No Postman requests are needed. If any build fails, stop and share only the relevant error (redact secrets).

## 2. GitHub repository

Sign in at https://github.com/new. Create a repository named `SmartBank`, initially private, with **no** initial README, license or .gitignore (this folder already contains a README). Then in a separate PowerShell:

```powershell
Set-Location 'G:\SmartBank'
git init
git add .
git status --short
```

Review staged filenames before committing. Do not include secrets, dumps, `.env` files, generated output, private training files or credentials. `.gitignore` excludes expected generated/private files, but does not remove previously tracked files. If a secret is already committed, rotate it and remove it from repository history before publishing. `frontend/package-lock.json` should now exist after the local build; commit it. Then:

```powershell
git commit -m "SmartBank full-stack portfolio release"
git branch -M main
git remote add origin https://github.com/YOUR_GITHUB_USERNAME/SmartBank.git
git push -u origin main
```

Replace `YOUR_GITHUB_USERNAME` with your username. If an `origin` already exists, inspect `git remote -v` and use `git remote set-url origin ...` only when you intend to replace it. Sign in to GitHub when prompted; never put a personal access token in the remote URL. On GitHub, open Actions and verify the three jobs (frontend, MySQL and PostgreSQL). Leave the repository private until you have reviewed it; a public repository is optional for Render deployment.

## 3. Free database (Neon PostgreSQL)

Recommended cloud path as checked on 10 December 2026: Neon Free PostgreSQL plus Render Free Docker Web Service. The local database remains MySQL. Aiven's free MySQL offering is being retired; this package includes a separate PostgreSQL schema specifically to avoid relying on that offering. PostgreSQL compatibility needs CI verification before deploying.

1. Sign in at https://console.neon.tech and create a **Free** project. Name it `smartbank`; select a region near your Render region. Keep the new database empty; default database `neondb` is fine.
2. In the Connect dialog use a **direct connection** (not pooled) for migrations, and copy the host, database name, user and password privately. The JDBC URL should have this shape:
   `jdbc:postgresql://YOUR_DIRECT_NEON_HOST:5432/neondb?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory`
   Substitute your host/database. Do not put the password into the URL. The explicit DefaultJavaSSLFactory uses Java trust roots; verify-full checks both certificate trust and host identity. If certificate verification fails, use the provider's documented CA trust configuration; do not turn off TLS.
3. Do not import your local MySQL dump. Flyway creates the new cloud schema. Use new fictional cloud users and an independently generated signing key.

## 4. Render — one web service, one free HTTPS URL

1. Sign in at https://dashboard.render.com and connect GitHub. Choose **New → Web Service** and select the SmartBank repository. Runtime **Docker**; branch `main`; root directory blank (repository root); Dockerfile path `./Dockerfile`. Choose **Free**. Do not add paid resources. Name e.g. `smartbank-portfolio` (actual available name may differ).
2. Set health check path `/api/v1/status`. Add the environment variables below in Render's private dashboard, not GitHub. Leave Render's automatic `PORT` unchanged. The Docker image serves the compiled React UI and API together; no separate Vercel site is needed.

| Name | Value |
|---|---|
| `SERVER_ADDRESS` | `0.0.0.0` |
| `SMARTBANK_PUBLIC_DEMO` | `true` |
| `SMARTBANK_MIGRATION_LOCATIONS` | `classpath:db/postgresql` |
| `SMARTBANK_DB_URL` | your direct JDBC PostgreSQL URL, with `sslmode=verify-full` |
| `SMARTBANK_DB_USER` | Neon database username |
| `SMARTBANK_DB_PASSWORD` | Neon database password |
| `SMARTBANK_JWT_SECRET` | newly generated Base64 secret (at least 32 random bytes) |
| `SMARTBANK_ADMIN_EMAIL` | optional, new fictional admin email; omit both admin vars if not needed |
| `SMARTBANK_ADMIN_PASSWORD` | optional, private strong password of 16–72 UTF-8 bytes |

Generate an independent deployment JWT secret in a private PowerShell terminal, copy to the Render dashboard only, clear clipboard afterward:

```powershell
$key = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($key); $rng.Dispose()
Set-Clipboard ([Convert]::ToBase64String($key))
[Array]::Clear($key,0,$key.Length); Remove-Variable key,rng
```

Paste privately into the Render secret field first, then run this separate command:

```powershell
Set-Clipboard ' '
```

3. Click Deploy Web Service. Render builds the Docker image and starts it. Review logs privately. A successful startup should report Flyway migrations, Tomcat and SmartBankApplication. Use the HTTPS `onrender.com` URL shown by Render, not an invented URL. `https://YOUR-SERVICE.onrender.com/api/v1/status` and `/api/v1/status/database` should return 200. Open `/` and register a **new fictional cloud customer**; confirm sign-in, dashboard and a simulated deposit. Verify administrator access privately if provisioned. Never post admin credentials or database keys in README.
4. Add the actual live URL to the README only after it works; commit and push. Share that URL and GitHub repository with recruiters. A purchased custom domain is unnecessary; Render includes an HTTPS subdomain.

### Free hosting constraints

Render Free has 512 MB RAM and sleeps after inactivity (documented 15 minutes at time of review); cold starts may take time and free usage is capped. Neon Free currently offers 1 GB storage and compute quotas per project. Check the plan at sign-up; avoid enabling paid usage. The Docker JVM is configured for a small memory footprint but has not been tested on Render's free instance; if startup exceeds memory or quota, do not upgrade without deciding to pay. These tiers can change or suspend idle/excessive services. The application is an educational demo, not production banking. Public registration is globally throttled per instance but can still be abused; keep the site temporary/private or disable it when no longer needed. Use fictional data only.

Sources checked 10 December 2026: https://render.com/docs/free ; https://render.com/docs/docker ; https://render.com/docs/web-services ; https://neon.com/blog/how-to-make-the-most-of-neons-free-plan ; https://aiven.io/free-mysql-database-retired .

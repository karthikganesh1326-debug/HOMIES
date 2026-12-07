# HOMIE admin setup

The backend creates the configured administrator only when `HOMIE_ADMIN_INITIAL_PASSWORD` or its compatibility alias `HOMIE_ADMIN_PASSWORD` is present and that email does not already exist. Set one in the backend process environment (do not add it to source control), then restart Spring Boot. The default administrator email is `karthikganesh1326@gmail.com`; override it with `HOMIE_ADMIN_EMAIL` if needed. A new account's initial password is hashed with the existing BCrypt encoder. Startup does not replace the password of an existing account. Remove the bootstrap variable after initialization; changing an existing administrator's password must be an explicit credential-management operation.

Configure `HOMIE_ADMIN_INITIAL_PASSWORD` in the Windows user environment settings before starting the backend. Choose a strong password of at least 12 characters. For a one-time process-only setup, enter it in the current PowerShell session without placing the value in a script or source file:

```powershell
$env:HOMIE_ADMIN_EMAIL = "karthikganesh1326@gmail.com"
$env:HOMIE_SUPPORT_EMAIL = "karthikganesh1326@gmail.com"
cd C:\HOMIE\backend
.\mvnw.cmd spring-boot:run
```

After the first successful initialization, remove the bootstrap password from the process environment. Use `http://localhost:5173/admin` to sign in. Database schema additions are applied idempotently by `AdminSchemaMigration` at backend startup; the migration adds role/status/suspension/account-created columns and creates the admin audit and report tables without deleting existing rows.

The report submission API is `POST /api/reports` with an authenticated HOMIE JWT and `{ "targetType": "POST|REEL|STORY|USER", "targetId": 123, "reason": "SPAM|HARASSMENT|INAPPROPRIATE_CONTENT|IMPERSONATION|FAKE_ACCOUNT|OTHER", "details": "..." }`.

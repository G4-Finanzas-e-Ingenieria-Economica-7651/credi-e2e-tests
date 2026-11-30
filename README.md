# Credi E2E Tests (Selenium 4 + JUnit 5)

Suite automatizada de pruebas end-to-end en navegador real (12 suites ordenadas, 63 pruebas) con Page Object Model, auditoria Checkstyle y cero esperas fijas (`Thread.sleep`).

## Ejecucion local (Docker Compose activo en localhost)

```powershell
.\mvnw.cmd clean test checkstyle:check
```

## Ejecucion contra entorno desplegado en Render

```powershell
$env:E2E_BASE_URL = 'https://credi-frontend.onrender.com'
$env:E2E_API_URL = 'https://credi-backend.onrender.com'
.\mvnw.cmd clean test checkstyle:check
```

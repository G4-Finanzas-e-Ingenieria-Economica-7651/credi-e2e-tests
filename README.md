# Credi E2E Tests (Selenium 4 + JUnit 5)

Suite automatizada de pruebas end-to-end en navegador real (12 suites ordenadas, 63 pruebas) con Page Object Model, auditoria Checkstyle y cero esperas fijas (`Thread.sleep`).

## Tecnologías
- Selenium 4.27.0, JUnit 5, AssertJ y Checkstyle
- Patrón Page Object Model, 12 suites ordenadas y 63 pruebas

## Ejecucion local (Docker Compose activo en localhost)

```powershell
.\mvnw.cmd clean test checkstyle:check
```

## Ejecucion contra entorno desplegado en Render

```powershell
$env:E2E_BASE_URL = 'https://credi-frontend-frhm.onrender.com'
$env:E2E_API_URL = 'https://credi-backend-5fir.onrender.com'
.\mvnw.cmd clean test checkstyle:check
```

## Despliegue en la nube (Render)
- Frontend (Static Site): https://credi-frontend-frhm.onrender.com
- Backend (Web Service Docker): https://credi-backend-5fir.onrender.com
  - Healthcheck: https://credi-backend-5fir.onrender.com/api/health
  - Topes BCRP vigentes: https://credi-backend-5fir.onrender.com/api/rate-caps/active?currency=PEN
  - Swagger UI: https://credi-backend-5fir.onrender.com/swagger/index.html
- Base de datos: PostgreSQL 16 gestionado en Render (`credi-postgres`, Oregon, Flyway V1 a V5); proyecto respaldo en Supabase us-east-1.

## Credenciales demo
| Perfil | Usuario | Clave |
|---|---|---|
| Tienda (Bodega Don José) | admin@donjose.pe | TiendaDonJose2026! |
| Cliente (con corte vencido) | maria.mendoza | ClienteMaria2026! |
| Cliente (al día) | carlos.ramos | ClienteCarlos2026! |
| Admin del sistema | admin@credi.pe | AdminCredi2026! |

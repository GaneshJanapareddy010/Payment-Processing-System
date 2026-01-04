# Environment Variables Setup

## Quick Start

For Docker Compose, the following environment variables are configured with defaults:

### Already Configured in docker-compose.yml:
- **JWT_SECRET**: `pw/5EZ/nXGSFryWu35ZgBshTr/k20if6XhRX0MC65KQ=` (default)
- **Database**: Automatically configured for PostgreSQL

### Required - Set These Before Running:

1. **Authorize.Net Credentials** (Required):
   ```bash
   AUTHORIZE_NET_API_LOGIN_ID=your_api_login_id
   AUTHORIZE_NET_TRANSACTION_KEY=your_transaction_key
   ```

## Option 1: Using .env File (Recommended)

Create a `.env` file in the project root:

```bash
# .env file
AUTHORIZE_NET_API_LOGIN_ID=your_api_login_id
AUTHORIZE_NET_TRANSACTION_KEY=your_transaction_key
JWT_SECRET=pw/5EZ/nXGSFryWu35ZgBshTr/k20if6XhRX0MC65KQ=
```

Docker Compose will automatically read from this file.

## Option 2: Export Environment Variables

**Windows PowerShell:**
```powershell
$env:AUTHORIZE_NET_API_LOGIN_ID="your_api_login_id"
$env:AUTHORIZE_NET_TRANSACTION_KEY="your_transaction_key"
$env:JWT_SECRET="pw/5EZ/nXGSFryWu35ZgBshTr/k20if6XhRX0MC65KQ="
```

**Windows Command Prompt:**
```cmd
set AUTHORIZE_NET_API_LOGIN_ID=your_api_login_id
set AUTHORIZE_NET_TRANSACTION_KEY=your_transaction_key
set JWT_SECRET=pw/5EZ/nXGSFryWu35ZgBshTr/k20if6XhRX0MC65KQ=
```

**macOS/Linux:**
```bash
export AUTHORIZE_NET_API_LOGIN_ID=your_api_login_id
export AUTHORIZE_NET_TRANSACTION_KEY=your_transaction_key
export JWT_SECRET=pw/5EZ/nXGSFryWu35ZgBshTr/k20if6XhRX0MC65KQ=
```

## Option 3: Update docker-compose.yml Directly

Edit `docker-compose.yml` and replace the placeholder values:

```yaml
environment:
  AUTHORIZE_NET_API_LOGIN_ID: your_actual_api_login_id
  AUTHORIZE_NET_TRANSACTION_KEY: your_actual_transaction_key
  JWT_SECRET: pw/5EZ/nXGSFryWu35ZgBshTr/k20if6XhRX0MC65KQ=
```

## Generate New JWT Secret

If you need to generate a new JWT secret:

**Windows PowerShell:**
```powershell
[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
```

**macOS/Linux:**
```bash
openssl rand -base64 32
```

## Security Notes

⚠️ **IMPORTANT:**
- Never commit `.env` file to version control (already in `.gitignore`)
- Never commit real credentials to `application.properties`
- Use different secrets for different environments (dev, staging, production)
- The JWT secret in docker-compose.yml is a default - change it for production!



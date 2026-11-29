# Pugazh Tex — Single-Service Deployment Guide

Pugazh Tex is packaged as a **single deployable service**: Vite builds the frontend directly into `backend/src/main/resources/static`, and Spring Boot serves both the SPA (with `SpaForwardController` fallback for non-`/api` routes) and the `/api/*` REST backend on the same origin.

The multi-stage `Dockerfile` builds the frontend (Node 20), packages the Spring Boot JAR (Maven + JDK 17), and runs on `eclipse-temurin:17-jre` as a **non-root user** (`appuser`) with `JAVA_OPTS="-Xmx300m -XX:+UseSerialGC"`.

---

## Required Production Environment Variables (`SPRING_PROFILES_ACTIVE=prod`)

`ProdConfigValidator` enforces these on startup and aborts boot if any mandatory value is missing or insecure:

| Variable | Description | Example |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Must be `prod` | `prod` |
| `PORT` | HTTP listen port (set automatically by Railway) | `8080` |
| `DB_URL` | JDBC MySQL 8 connection string | `jdbc:mysql://host:3306/pugazhtex_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | MySQL username | `pugazh_user` |
| `DB_PASSWORD` | MySQL password | *(strong random password)* |
| `APP_JWT_SECRET` | **Minimum 32 bytes** HMAC-SHA256 signing key | *(generate with `openssl rand -base64 48`)* |
| `APP_ADMIN_PASSWORD` | Initial admin password (only used once when no ADMIN exists in DB) | *(strong password)* |
| `APP_CORS_ALLOWED_ORIGINS` | Exact `https://` origin(s), comma-separated, **no wildcards** | `https://yourdomain.com` |
| `UPLOAD_DIR` | Directory where product images are saved (mount persistent volume here) | `/app/uploads` |
| `APP_TRUSTED_PROXIES` | Comma-separated proxy IPs allowed to supply `X-Forwarded-For` | `127.0.0.1,::1` |

Optional overrides: `APP_ADMIN_NAME`, `APP_ADMIN_EMAIL`, `APP_ADMIN_PHONE`, `APP_NOTIFICATION_ADMIN_MOBILE`, `SMS_PROVIDER`, `SMS_GATEWAY_API_KEY`, `WHATSAPP_API_TOKEN`, `JAVA_OPTS`.

---

## Option A: Deploy on Railway (Single Service + MySQL + Persistent Volume)

### 1. Create the Project & MySQL Database
1. Log in to [Railway](https://railway.app) and click **New Project**.
2. Click **+ New → Database → Add MySQL** to provision a managed MySQL 8 service (typically named `MySQL`).
3. Click **+ New → GitHub Repo** and select your Pugazh Tex repository.
   - Railway automatically detects `railway.toml` and builds the root `Dockerfile`.

### 2. Mount a Persistent Volume for Uploaded Product Images
Uploaded saree photos are written to the directory specified by `UPLOAD_DIR` (`/app/uploads` by default). Without a volume, uploaded files are lost on every redeploy.

1. Open your **App Service** in Railway → **Volumes** tab → **Add Volume**.
2. Set **Mount Path** to:
   ```
   /app/uploads
   ```
3. Make sure your `UPLOAD_DIR` environment variable matches the exact mount path (`/app/uploads`).
   > **Note on Railway Volume Permissions:** Railway mounts new volumes owned by `root:root`. Because the Docker image runs as non-root `appuser`, either set `RAILWAY_RUN_UID=0` in Railway Variables (so Railway runs/mounts with write access) or initialize ownership on first mount.

### 3. Map Railway MySQL Variables & Configure App Variables
In your **App Service → Variables** tab, add the following variables. Railway's MySQL plugin exposes `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, and `MYSQLPASSWORD`, which you reference directly:

```env
SPRING_PROFILES_ACTIVE=prod
UPLOAD_DIR=/app/uploads

# Railway MySQL Variable Mapping
DB_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=${{MySQL.MYSQLUSER}}
DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}

# Security & Admin Bootstrap
APP_JWT_SECRET=<generate-a-32+-char-random-secret>
APP_ADMIN_PASSWORD=<your-strong-admin-password>
APP_CORS_ALLOWED_ORIGINS=https://<your-service>.up.railway.app
```

*(If your Railway MySQL service is named something other than `MySQL`, replace `MySQL.` with that exact service name.)*

### 4. Generate a Public HTTPS Domain & Verify
1. Go to **App Service → Settings → Networking → Generate Domain**.
2. Copy the generated `https://...up.railway.app` URL and set it as `APP_CORS_ALLOWED_ORIGINS` (exact `https://` origin, no trailing slash).
3. Wait for the deployment to go **Active** (Railway checks `/api/categories` automatically).
4. Verify:
   - Open `https://<your-service>.up.railway.app` → storefront loads.
   - Open `https://<your-service>.up.railway.app/api/categories` → returns JSON categories.
   - Sign in as Admin at `/#/login` using `svasanthakumars183@gmail.com` and your `APP_ADMIN_PASSWORD`.

---

## Option B: Deploy on an Ubuntu VPS (Docker Compose + Nginx + Let's Encrypt HTTPS)

Tested on **Ubuntu 22.04 / 24.04 LTS** (1 GB+ RAM recommended).

### 1. Install Docker, Docker Compose, Nginx & Certbot
```bash
sudo apt update && sudo apt upgrade -y
sudo apt install -y ca-certificates curl gnupg nginx certbot python3-certbot-nginx ufw

# Install Docker Engine + Compose plugin
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
newgrp docker

# Configure firewall (SSH + HTTP + HTTPS only; keep 8080 and 3306 closed!)
sudo ufw allow OpenSSH
sudo ufw allow 'Nginx Full'
sudo ufw enable
```

### 2. Clone the Repository & Create `.env`
```bash
git clone https://github.com/vasanthkr1107/PRS.git /opt/pugazhtex
cd /opt/pugazhtex
cp .env.example .env
nano .env
```

Fill in strong values in `.env`:
```env
MYSQL_DATABASE=pugazhtex_db
MYSQL_ROOT_PASSWORD=<strong-mysql-root-password>
DB_USERNAME=pugazh_app
DB_PASSWORD=<strong-mysql-app-password>

APP_JWT_SECRET=<output of: openssl rand -base64 48>
APP_ADMIN_PASSWORD=<strong-admin-password>
APP_CORS_ALLOWED_ORIGINS=https://yourdomain.com,https://www.yourdomain.com
APP_TRUSTED_PROXIES=127.0.0.1,::1
UPLOAD_DIR=/app/uploads
```

Lock down `.env` permissions:
```bash
chmod 600 .env
```

### 3. Build & Start the Stack (`app` + `mysql:8`)
```bash
docker compose up -d --build
docker compose ps
docker compose logs -f app
```
Wait until logs show `Started PugazhTexApplication` and Flyway reports migrations `V1`–`V6` succeeded.

Verify locally on the VPS:
```bash
curl -s http://127.0.0.1:8080/api/categories
```

### 4. Configure Nginx & Issue Free HTTPS Certificate (Let's Encrypt)
1. Point your domain's DNS `A` record (`yourdomain.com` and `www.yourdomain.com`) to your VPS public IP.
2. Create the ACME challenge folder and obtain certificates:
   ```bash
   sudo mkdir -p /var/www/certbot
   sudo certbot certonly --nginx -d yourdomain.com -d www.yourdomain.com
   ```
3. Install the provided `nginx.conf`:
   ```bash
   sudo cp /opt/pugazhtex/nginx.conf /etc/nginx/sites-available/pugazhtex
   sudo sed -i 's/yourdomain.com/YOUR_REAL_DOMAIN.com/g' /etc/nginx/sites-available/pugazhtex
   sudo ln -sf /etc/nginx/sites-available/pugazhtex /etc/nginx/sites-enabled/pugazhtex
   sudo rm -f /etc/nginx/sites-enabled/default
   sudo nginx -t && sudo systemctl reload nginx
   ```
4. Verify automatic SSL renewal:
   ```bash
   sudo certbot renew --dry-run
   ```

### 5. Updating & Backing Up on VPS
- **Deploy new commits:**
  ```bash
  cd /opt/pugazhtex
  git pull origin main
  docker compose up -d --build
  ```
- **Backup MySQL database:**
  ```bash
  docker compose exec -T mysql sh -c 'exec mysqldump -u root -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' > backup-$(date +%F).sql
  ```
- **Persistent volumes** (`mysql_data` and `uploads_data`) are preserved across container rebuilds and restarts. Never run `docker compose down -v` in production (the `-v` flag deletes volumes).

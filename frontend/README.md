# Frontend

## Local development

The frontend is a Vite app and runs directly on your machine; it is not part of Docker Compose.

```powershell
npm.cmd install
npm.cmd run dev
```

Vite reads `SERVICES_HOST` from the repository-root `.env` and proxies `/api` and `/ws` to the gateway at `http://SERVICES_HOST:8080`. Change `SERVICES_HOST` to the host/IP that can reach the gateway, then restart Vite to apply it; no source edit is needed. The Vite server listens on all interfaces so another device on the network can open the frontend using this PC's IP and Vite's printed port.

## Checks

```powershell
npm.cmd run lint
npm.cmd run build
```

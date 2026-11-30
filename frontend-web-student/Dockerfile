# =============================================================================
# Stage 1: Build Vue 3 Student Arena SPA (Node 22 Alpine)
# =============================================================================
FROM node:22-alpine AS builder

WORKDIR /app

COPY package.json package-lock.json* ./
RUN npm install --no-audit --no-fund

COPY . .
ENV VITE_API_BASE_URL=/api/v1
RUN npm run build

# =============================================================================
# Stage 2: Serve SPA & Reverse-Proxy /api qua Nginx Alpine
# =============================================================================
FROM nginx:1.27-alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:80/ || exit 1

CMD ["nginx", "-g", "daemon off;"]

# Build context là thư mục gốc repo (xem docker-compose.yml)

# ---- Stage 1: build React/Vite ra file tĩnh ----
FROM node:22-slim AS build
WORKDIR /repo

# Copy các package.json của workspace trước để cache bước npm ci
COPY package.json package-lock.json ./
COPY apps/web/package.json apps/web/
COPY packages/shared/package.json packages/shared/
RUN npm ci

COPY packages/shared packages/shared
COPY apps/web apps/web
RUN npm run build -w @restaurant/web

# ---- Stage 2: phục vụ file tĩnh bằng nginx ----
FROM nginx:alpine
COPY apps/web/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /repo/apps/web/dist /usr/share/nginx/html

EXPOSE 80

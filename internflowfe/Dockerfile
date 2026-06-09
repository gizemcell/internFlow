# 1. Aşama: Build (Derleme) Aşaması
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

# 2. Aşama: Nginx ile Sunma Aşaması
FROM nginx:alpine
# Derlenen React dosyalarını Nginx'in sunacağı klasöre kopyala
COPY --from=build /app/dist /usr/share/nginx/html
# React Router ayarını kopyala
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
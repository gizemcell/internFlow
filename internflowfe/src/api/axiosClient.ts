// src/api/axiosClient.ts
import axios from "axios";

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL || "http://localhost:8080",
  headers: {
    "Content-Type": "application/json",
  },
});

// Automatically attach the JWT Token if the user is logged in
// axiosClient.ts içindeki Request Interceptor güncellemesi:
axiosClient.interceptors.request.use((config) => {
  const sessionData = localStorage.getItem("user_session"); 
  if (sessionData) {
    try {
      const { token } = JSON.parse(sessionData);
      if (token) {
        config.headers.Authorization = `Bearer ${token}`;
      }
    } catch (error) {
      console.error("Local storage veri formatı bozuk, token alınamadı", error);
      // Gerekirse hatalı datayı temizle: localStorage.removeItem("user_session");
    }
  }
  return config;
});
axiosClient.interceptors.response.use(
  (response) => response, // Başarılı cevapları doğrudan geçir
  (error) => {
    // Eğer backend 401 (Unauthorized) dönerse token geçersizdir veya süresi dolmuştur
    if (error.response && error.response.status === 401) {
      console.warn("Token süresi doldu veya geçersiz. Çıkış yapılıyor...");
      localStorage.removeItem("user_session");
      // Kullanıcıyı login sayfasına yönlendir (Eğer react-router kullanıyorsan window.location ideal bir fallback'tir)
      window.location.href = "/login"; 
    }
    return Promise.reject(error);
  }
);
export default axiosClient;

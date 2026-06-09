import axiosClient from "./axiosClient";
import axios from "axios";

export type UserRole = "admin" | "student" | "coordinator" | "supervisor";

export interface LoginRequest {
  email: string;
  password?: string;
}

export interface LoginResponse {
  userId: string | null;
  email: string;
  fullName: string;
  role: "ADMIN" | "STUDENT" | "COORDINATOR" | "SUPERVISOR";
  studentId?: number;
  token: string;
}

export const authApi = {
  login: async (credentials: { email: string; password?: string }): Promise<LoginResponse> => {
    try {
      // axiosClient zaten http://localhost:8080 kısmını biliyor
      const response = await axiosClient.post<LoginResponse>("/api/v1/auth/login", credentials);
      return response.data;
    } catch (error) {
      if (axios.isAxiosError(error) && error.response) {
        throw new Error(error.response.data.message || "Hatalı e-posta veya şifre!");
      }
      throw new Error("Sunucuya bağlanılamadı.");
    }
  },

  magicLogin: async (token: string): Promise<LoginResponse> => {
    const { data } = await axiosClient.get<LoginResponse>("/api/v1/auth/magic-login", {
      params: { token }
    });
    return data;
  },

  recoverPassword: async (email: string): Promise<{ message: string }> => {
    try {
      const response = await axiosClient.post<{ message: string }>("/api/v1/auth/recover", { email });
      return response.data;
    } catch (error) {
      if (axios.isAxiosError(error) && error.response) {
        throw new Error(error.response.data.message || "Failed to send reset email.");
      }
      throw new Error("Could not connect to the server.");
    }
  },

  resetPassword: async (
    token: string,
    newPassword: string,
    confirmPassword: string
  ): Promise<{ message: string }> => {
    try {
      const response = await axiosClient.post<{ message: string }>("/api/v1/auth/reset-password", {
        token,
        newPassword,
        confirmPassword,
      });
      return response.data;
    } catch (error) {
      if (axios.isAxiosError(error) && error.response) {
        throw new Error(error.response.data.message || "Failed to reset password.");
      }
      throw new Error("Could not connect to the server.");
    }
  },
};
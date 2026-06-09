
import { createContext, useContext, useState, ReactNode, useEffect } from "react";
import { authApi, UserRole, LoginResponse } from "@/api/authApi";

export type { UserRole };

interface AuthContextType {
  userId: string | null;
  role: UserRole | null;
  userName: string;
  studentId: number | null;
  token: string | null; // JWT token için eklendi
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
  magicLogin: (token: string) => Promise<void>;
  isLoading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
};
export function AuthProvider({ children }: { children: ReactNode }) {
  const [userId, setUserId] = useState<string | null>(null);
  const [role, setRole] = useState<UserRole | null>(null);
  const [userName, setUserName] = useState<string>("");
  const [studentId, setStudentId] = useState<number | null>(null);
  const [token, setToken] = useState<string | null>(null); // Token state'i eklendi
  const [isLoading, setIsLoading] = useState<boolean>(true);

  useEffect(() => {
    const saved = localStorage.getItem("user_session");
    if (saved) {
      // savedToken parse edilip state'e aktarılıyor
      const { userId: savedUserId, fullName, role: savedRole, studentId: savedId, token: savedToken } = JSON.parse(saved);
      setUserId(savedUserId || null);
      setRole(savedRole);
      setUserName(fullName);
      setStudentId(savedId || null);
      setToken(savedToken || null);
    }
    setIsLoading(false);
  }, []);

  const login = async (email: string, password: string) => {
    try {
      const data: LoginResponse = await authApi.login({
        email,
        password
      });

      const formattedRole = data.role.toLowerCase() as UserRole;

      setUserId(data.userId);
      setRole(formattedRole);
      setUserName(data.fullName);
      setStudentId(data.studentId || null);
      setToken(data.token); // Token state'e kaydediliyor

      localStorage.setItem("user_session", JSON.stringify({
        userId: data.userId,
        fullName: data.fullName,
        role: formattedRole,
        studentId: data.studentId,
        token: data.token // Token tarayıcıya kaydediliyor
      }));

    } catch (error: any) {
      const errorMsg = error.response?.data?.message || error.message || "Login failed!";
      throw new Error(errorMsg);
    }
  };

  const logout = () => {
    setUserId(null);
    setRole(null);
    setUserName("");
    setStudentId(null);
    setToken(null); // Çıkışta token temizleniyor
    localStorage.removeItem("user_session");
  };

  // İsteğin üzerine magicLogin'e HİÇBİR ŞEKİLDE dokunulmadı
  const magicLogin = async (token: string) => {
  try {
    const data = await authApi.magicLogin(token);
    const formattedRole = data.role.toLowerCase() as UserRole;

    setUserId(data.userId);
    setRole(formattedRole);
    setUserName(data.fullName);
    setStudentId(data.studentId || null);
    setToken(data.token); // EKLENDİ: Backend'den gelen JWT token state'e yazılıyor

    localStorage.setItem("user_session", JSON.stringify({
      userId: data.userId,
      fullName: data.fullName,
      role: formattedRole,
      studentId: data.studentId,
      token: data.token // EKLENDİ: JWT token tarayıcıya kaydediliyor
    }));
  } catch (error) {
    console.error("Magic login failed:", error);
    throw error;
  }
};

  return (
    // Token değeri Context'e eklendi
    <AuthContext.Provider value={{ userId, role, userName, studentId, token, login, logout, magicLogin, isLoading }}>
      {children}
    </AuthContext.Provider>
  );
}

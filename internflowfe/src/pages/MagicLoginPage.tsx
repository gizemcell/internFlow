import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { useAuth } from "@/contexts/AuthContext";
import { Loader2, AlertCircle } from "lucide-react";

export default function MagicLoginPage() {
  const [searchParams] = useSearchParams();
  const { magicLogin } = useAuth()!;
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);

  const token = searchParams.get("token");
  console.log(token)

  useEffect(() => {
    if (!token) {
      setError("Geçersiz link. Lütfen e-postanızı kontrol edin.");
      return;
    }

    magicLogin(token)
      .then(() => {
        navigate("/supervisor/");
      })
      .catch((err) => {
        setError("Linkin süresi dolmuş veya geçersiz.");
      });
  }, [token, magicLogin, navigate]);

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center h-screen text-slate-800">
        <AlertCircle className="w-12 h-12 text-red-500 mb-4" />
        <h1 className="text-xl font-bold">Giriş Başarısız</h1>
        <p className="text-slate-500 mb-4">{error}</p>
        <button 
          onClick={() => navigate("/login")}
          className="px-4 py-2 bg-blue-600 text-white rounded-md"
        >
          Giriş Sayfasına Dön
        </button>
      </div>
    );
  }

  return (
    <div className="flex flex-col items-center justify-center h-screen bg-slate-50">
      <Loader2 className="w-10 h-10 animate-spin text-blue-600 mb-4" />
      <h1 className="text-lg font-medium text-slate-700">Kimlik doğrulanıyor...</h1>
      <p className="text-slate-500 italic text-sm">Lütfen bekleyin, Dashboard'a yönlendiriliyorsunuz.</p>
    </div>
  );
}
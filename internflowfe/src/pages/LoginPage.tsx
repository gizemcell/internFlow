import { useState } from "react";
import { useAuth } from "@/contexts/AuthContext";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from "@/components/ui/card";
import { GraduationCap, AlertCircle, Loader2 } from "lucide-react";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription } from "@/components/ui/dialog";
import { authApi } from "@/api/authApi";

export default function LoginPage() {
  const { login } = useAuth();
  
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  
  const [forgotOpen, setForgotOpen] = useState(false);
  const [resetEmail, setResetEmail] = useState("");
  const [resetSent, setResetSent] = useState(false);
  const [resetError, setResetError] = useState("");
  const [isRecovering, setIsRecovering] = useState(false);

  const onLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    
    if (!email || !password) {
      setError("Please enter both email and password.");
      return;
    }

    try {
      // 1. Gerçek API'ye gitmeyi dene
      // AuthContext'teki login başarılı olursa App.tsx seni otomatik olarak doğru role göre yönlendirecek
      await login(email, password); 
    } catch (err: any) {
      // API hata dönerse (yanlış şifre vb.) ekranda göster
      setError(err.message || "Invalid credentials. Please try again.");
    }
  };

  const onForgotPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setResetError("");

    if (!resetEmail) {
      setResetError("Please enter your email address.");
      return;
    }

    setIsRecovering(true);
    try {
      await authApi.recoverPassword(resetEmail);
      setResetSent(true);
    } catch (err: any) {
      setResetError(err.message || "Something went wrong. Please try again.");
    } finally {
      setIsRecovering(false);
    }
  };

  const handleForgotOpenChange = (open: boolean) => {
    setForgotOpen(open);
    if (!open) {
      // Reset dialog state when closing
      setResetEmail("");
      setResetSent(false);
      setResetError("");
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-background p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="text-center">
          <div className="flex justify-center mb-2">
            <div className="h-12 w-12 rounded-xl bg-primary flex items-center justify-center">
              <GraduationCap className="h-7 w-7 text-primary-foreground" />
            </div>
          </div>
          <CardTitle className="text-2xl">InternFlow</CardTitle>
          <CardDescription>Internship Management System</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={onLogin} className="space-y-4">
            {error && (
              <div className="flex items-center gap-2 rounded-md bg-destructive/10 p-3 text-sm text-destructive">
                <AlertCircle className="h-4 w-4 shrink-0" /> {error}
              </div>
            )}
            <div className="space-y-2">
              <Label htmlFor="email">Email</Label>
              <Input 
                id="email" 
                type="email" 
                placeholder="you@university.edu" 
                value={email} 
                onChange={(e) => setEmail(e.target.value)} 
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="password">Password</Label>
              <Input 
                id="password" 
                type="password" 
                placeholder="••••••••" 
                value={password} 
                onChange={(e) => setPassword(e.target.value)} 
              />
            </div>
            <Button type="submit" className="w-full">Log In</Button>
            <button 
              type="button" 
              className="text-sm text-primary hover:underline w-full text-center" 
              onClick={() => setForgotOpen(true)}
            >
              Forgot Password?
            </button>
          </form>
        </CardContent>
      </Card>

      <Dialog open={forgotOpen} onOpenChange={handleForgotOpenChange}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Recover Password</DialogTitle>
            <DialogDescription>Enter your registered email to receive a reset link.</DialogDescription>
          </DialogHeader>
          {resetSent ? (
            <div className="text-center py-4">
              <p className="text-green-600 font-medium">✓ Password reset link sent!</p>
              <p className="text-sm text-muted-foreground mt-1">Check your email inbox. The link expires in 15 minutes.</p>
              <Button className="mt-4" onClick={() => handleForgotOpenChange(false)}>Back to Login</Button>
            </div>
          ) : (
            <form onSubmit={onForgotPassword} className="space-y-4">
              {resetError && (
                <div className="flex items-center gap-2 rounded-md bg-destructive/10 p-3 text-sm text-destructive">
                  <AlertCircle className="h-4 w-4 shrink-0" /> {resetError}
                </div>
              )}
              <Input 
                id="recover-email"
                type="email"
                placeholder="you@university.edu" 
                value={resetEmail} 
                onChange={(e) => setResetEmail(e.target.value)} 
                required 
                disabled={isRecovering}
              />
              <Button type="submit" className="w-full" disabled={isRecovering}>
                {isRecovering ? (
                  <><Loader2 className="mr-2 h-4 w-4 animate-spin" /> Sending…</>
                ) : (
                  "Send Reset Link"
                )}
              </Button>
            </form>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}
import { useState, useEffect } from "react";
import { useSearchParams, useNavigate } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from "@/components/ui/card";
import { GraduationCap, AlertCircle, CheckCircle2, Loader2 } from "lucide-react";
import { authApi } from "@/api/authApi";

export default function RecoverPasswordPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const token = searchParams.get("token");

  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const [success, setSuccess] = useState(false);
  const [countdown, setCountdown] = useState(5);

  // After success, count down and redirect to login
  useEffect(() => {
    if (!success) return;
    if (countdown <= 0) {
      navigate("/", { replace: true });
      return;
    }
    const timer = setTimeout(() => setCountdown((c) => c - 1), 1000);
    return () => clearTimeout(timer);
  }, [success, countdown, navigate]);

  const onSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");

    if (!newPassword || !confirmPassword) {
      setError("Please fill in both password fields.");
      return;
    }

    if (newPassword !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setIsLoading(true);
    try {
      await authApi.resetPassword(token!, newPassword, confirmPassword);
      setSuccess(true);
    } catch (err: any) {
      setError(err.message || "Something went wrong. Please try again.");
    } finally {
      setIsLoading(false);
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
          <CardTitle className="text-2xl">Reset Password</CardTitle>
          <CardDescription>InternFlow — Internship Management System</CardDescription>
        </CardHeader>
        <CardContent>
          {/* Invalid / missing token */}
          {!token && (
            <div className="space-y-4 text-center">
              <div className="flex flex-col items-center gap-2 rounded-md bg-destructive/10 p-4 text-sm text-destructive">
                <AlertCircle className="h-6 w-6" />
                <p className="font-medium">Invalid reset link</p>
                <p className="text-muted-foreground text-xs">
                  This link is missing a reset token. Please request a new password reset from the login page.
                </p>
              </div>
              <Button
                id="back-to-login-btn"
                className="w-full"
                onClick={() => navigate("/", { replace: true })}
              >
                Back to Login
              </Button>
            </div>
          )}

          {/* Success state */}
          {token && success && (
            <div className="space-y-4 text-center">
              <div className="flex flex-col items-center gap-2 rounded-md bg-green-500/10 p-4 text-sm text-green-700">
                <CheckCircle2 className="h-6 w-6" />
                <p className="font-medium">Password updated successfully!</p>
                <p className="text-muted-foreground text-xs">
                  You can now log in with your new password.
                </p>
              </div>
              <p className="text-sm text-muted-foreground">
                Redirecting to login in {countdown}s…
              </p>
              <Button
                id="go-to-login-btn"
                className="w-full"
                onClick={() => navigate("/", { replace: true })}
              >
                Go to Login
              </Button>
            </div>
          )}

          {/* Reset form */}
          {token && !success && (
            <form onSubmit={onSubmit} className="space-y-4">
              {error && (
                <div className="flex items-center gap-2 rounded-md bg-destructive/10 p-3 text-sm text-destructive">
                  <AlertCircle className="h-4 w-4 shrink-0" /> {error}
                </div>
              )}
              <div className="space-y-2">
                <Label htmlFor="new-password">New Password</Label>
                <Input
                  id="new-password"
                  type="password"
                  placeholder="••••••••"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  disabled={isLoading}
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="confirm-password">Confirm New Password</Label>
                <Input
                  id="confirm-password"
                  type="password"
                  placeholder="••••••••"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  disabled={isLoading}
                />
              </div>
              <Button
                id="reset-password-btn"
                type="submit"
                className="w-full"
                disabled={isLoading}
              >
                {isLoading ? (
                  <><Loader2 className="mr-2 h-4 w-4 animate-spin" /> Resetting…</>
                ) : (
                  "Set New Password"
                )}
              </Button>
              <button
                type="button"
                className="text-sm text-primary hover:underline w-full text-center"
                onClick={() => navigate("/", { replace: true })}
              >
                Back to Login
              </button>
            </form>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

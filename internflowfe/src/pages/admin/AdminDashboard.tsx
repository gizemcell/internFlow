import { useEffect, useState } from "react";
import { Card, CardContent } from "@/components/ui/card";
import { Users, Calendar, FileText, BarChart3, Loader2, AlertCircle } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { adminApi, AdminDashboardStats } from "@/api/adminApi";

export default function AdminDashboard() {
  const navigate = useNavigate();
  const [stats, setStats] = useState<AdminDashboardStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    adminApi
      .getDashboardStats()
      .then((data) => setStats(data))
      .catch(() => setError("Failed to load dashboard statistics. Please try again."))
      .finally(() => setLoading(false));
  }, []);

  const cards = stats
    ? [
        { label: "Total Users", value: stats.totalUsers, icon: Users, color: "text-primary", href: "/admin/users" },
        { label: "Active Semesters", value: stats.activeSemesters, icon: Calendar, color: "text-success", href: "/admin/semesters" },
        { label: "FAQ Entries", value: stats.faqEntries, icon: FileText, color: "text-info", href: "/admin/faq" },
        { label: "Audit Actions", value: stats.auditActions, icon: BarChart3, color: "text-warning", href: "#" },
      ]
    : [];

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">Admin Dashboard</h1>

      {loading && (
        <div className="flex items-center gap-2 text-muted-foreground">
          <Loader2 className="h-5 w-5 animate-spin" />
          <span>Loading statistics…</span>
        </div>
      )}

      {error && (
        <div className="flex items-center gap-2 text-destructive">
          <AlertCircle className="h-5 w-5" />
          <span>{error}</span>
        </div>
      )}

      {!loading && !error && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {cards.map((s) => (
            <Card
              key={s.label}
              className="cursor-pointer hover:shadow-md transition-shadow"
              onClick={() => navigate(s.href)}
            >
              <CardContent className="pt-6 flex items-center gap-4">
                <s.icon className={`h-10 w-10 ${s.color}`} />
                <div>
                  <p className="text-3xl font-bold">{s.value}</p>
                  <p className="text-sm text-muted-foreground">{s.label}</p>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}

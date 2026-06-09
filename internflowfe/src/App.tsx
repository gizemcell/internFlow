import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter, Route, Routes, Navigate } from "react-router-dom";
import { Toaster as Sonner } from "@/components/ui/sonner";
import { Toaster } from "@/components/ui/toaster";
import { TooltipProvider } from "@/components/ui/tooltip";
import { AuthProvider, useAuth } from "@/contexts/AuthContext";
import { ReportProvider, useReport } from "./contexts/ReportContext";
import { InternshipProvider } from "./contexts/InternshipContext";
import { DashboardLayout } from "@/components/DashboardLayout";
import LoginPage from "@/pages/LoginPage";
import NotFound from "@/pages/NotFound";
import AdminDashboard from "@/pages/admin/AdminDashboard";
import AdminUsersPage from "@/pages/admin/AdminUsersPage";
import AdminSemestersPage from "@/pages/admin/AdminSemestersPage";
import AdminRulesPage from "@/pages/admin/AdminRulesPage";
import AdminFAQPage from "@/pages/admin/AdminFAQPage";
import AdminFAQManagementPage from "@/pages/admin/AdminFAQManagementPage";
import StudentInternshipsPage from "@/pages/student/StudentInternshipsPage";
import StudentReportPage from "@/pages/student/StudentReportPage";
import StudentSurveysPage from "@/pages/student/StudentSurveysPage";
import StudentFAQPage from "@/pages/student/StudentFAQPage";
import CoordinatorSemestersPage from "@/pages/coordinator/CoordinatorSemestersPage";
import CoordinatorStudentsPage from "@/pages/coordinator/CoordinatorStudentsPage";
import CoordinatorStatisticsPage from "@/pages/coordinator/CoordinatorStatisticsPage";
import CoordinatorFAQPage from "@/pages/coordinator/CoordinatorFAQPage";
import SupervisorEvaluationPage from "@/pages/supervisor/SupervisorEvaluationPage";
import { FeedbackProvider } from "./contexts/FeedbackContext";
import MagicLoginPage from "./pages/MagicLoginPage";
import RecoverPasswordPage from "./pages/RecoverPasswordPage";
import SupervisorInternsPage from "./pages/supervisor/SupervisorInternsPage";
import ReportReviewPage from "./pages/ReportReviewPage";
import { Loader2 } from "lucide-react";
import EvaluationReviewPage from "./pages/EvaluationReviewPage";

const queryClient = new QueryClient();

function AppRoutes() {
  const { role, isLoading } = useAuth();
  console.log("Current Auth Role:", role);

  if (isLoading) {
    return (
      <div className="flex h-screen w-full items-center justify-center">
        <Loader2 className="w-8 h-8 animate-spin text-primary" />
      </div>
    );
  }

  if (!role) {
    return (
      <Routes>
        <Route path="/" element={<LoginPage />} />
        <Route path="/magic-login" element={<MagicLoginPage />} />
        <Route path="/recover-password" element={<RecoverPasswordPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    );
  }

  return (
    <DashboardLayout>
      <Routes>
        {/* Admin */}
        <Route path="/admin" element={<AdminDashboard />} />
        <Route path="/admin/users" element={<AdminUsersPage />} />
        <Route path="/admin/semesters" element={<AdminSemestersPage />} />
        <Route path="/admin/rules" element={<AdminRulesPage />} />
        <Route path="/admin/content" element={<AdminFAQPage />} />
        <Route path="/admin/content/faq" element={<AdminFAQManagementPage />} />
        {/* Student */}
        <Route path="/student" element={<StudentInternshipsPage />} />
        <Route path="/student/report/:id" element={<StudentReportPage />} />
        <Route path="/student/surveys" element={<StudentSurveysPage />} />
        <Route path="/student/faq" element={<StudentFAQPage />} />
        {/* Coordinator */}
        <Route path="/coordinator" element={<CoordinatorSemestersPage />} />
        <Route path="/coordinator/students" element={<CoordinatorStudentsPage />} />
        <Route path="/coordinator/statistics" element={<CoordinatorStatisticsPage />} />
        <Route path="/coordinator/faq" element={<CoordinatorFAQPage />} />
        <Route path="/coordinator/report-review/:internshipId" element={<ReportReviewPage role="COORDINATOR" />} />
        <Route path="/coordinator/evaluation-review/:internshipId" element={<EvaluationReviewPage />} />
        {/* Supervisor */}
        <Route path="/supervisor" element={<SupervisorInternsPage />} />
        <Route path="/supervisor/report/:internshipId" element={<ReportReviewPage role="SUPERVISOR" />} />
        <Route path="/supervisor/evaluation/:internshipId" element={<SupervisorEvaluationPage />} />
        <Route path="/supervisor/evaluation-review/:internshipId" element={<EvaluationReviewPage />} />
        {/* Fallback */}
        <Route path="/" element={<Navigate to={`/${role}`} replace />} />
        <Route path="*" element={<NotFound />} />
      </Routes>
    </DashboardLayout>
  );
}

const App = () => (
  <QueryClientProvider client={queryClient}>
    <TooltipProvider>
      <Toaster />
      <Sonner
        position="bottom-right"
        toastOptions={{
          classNames: {
            success: "bg-emerald-500 text-white border-emerald-700",
            error: "bg-rose-600 text-white border-rose-800",
            info: "bg-sky-500 text-white border-sky-700",
            warning: "bg-amber-400 text-amber-950 border-amber-500",
          }
        }}
      />
      <AuthProvider>
        <InternshipProvider>
          <ReportProvider>
            <FeedbackProvider>
              <BrowserRouter>
                <AppRoutes />
              </BrowserRouter>
            </FeedbackProvider>
          </ReportProvider>
        </InternshipProvider>
      </AuthProvider>
    </TooltipProvider>
  </QueryClientProvider>
);

export default App;

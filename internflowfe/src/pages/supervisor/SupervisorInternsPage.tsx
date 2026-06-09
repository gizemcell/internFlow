import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Input } from "@/components/ui/input";
import { getCoordinatorStudentRecords, getSupervisorInterns, type CoordinatorStudentRecord } from "@/api/internshipApi";
import { Loader2, MoreHorizontal, Search } from "lucide-react";
import { useInternships } from "@/contexts/InternshipContext";
import { useAuth } from "@/contexts/AuthContext";
import { getReport, ReportType } from "@/api/reportApi";

type DocStatus = "validated" | "submitted" | "not_submitted" | "late" | "revision";

interface StudentDocument {
  name: string;
  status: DocStatus;
  submittedAt?: string;
  feedback?: string;
}

interface StudentRecord {
  id: string;
  internshipId: string;
  name: string;
  studentNo: string;
  company: string;
  course: string;
  status: "ONGOING" | "PENDING" | "COMPLETED" | "CANCELLED";
  documents: StudentDocument[];
}

const docStatusStyles: Record<DocStatus, string> = {
  validated: "bg-success text-success-foreground",
  submitted: "bg-info text-info-foreground",
  not_submitted: "bg-muted text-muted-foreground",
  late: "bg-destructive text-destructive-foreground",
  revision: "bg-warning text-warning-foreground",
};

const statusStyles: Record<StudentRecord["status"], string> = {
  COMPLETED: "bg-success text-success-foreground",
  PENDING: "bg-muted text-muted-foreground",
  CANCELLED: "bg-warning text-warning-foreground",
  ONGOING: "bg-info text-info-foreground",
};

const formatSubmittedAt = (value?: string | null) => {
  if (!value) return undefined;

  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) {
    return undefined;
  }

  return parsed.toLocaleDateString("en-CA");
};

const mapReportStatusToDocumentStatus = (
  reportStatus: CoordinatorStudentRecord["reportStatus"],
): DocStatus => {
  if (reportStatus === "APPROVED") return "validated";
  if (reportStatus === "COORDINATOR_REVISION_REQUESTED") return "revision";
  if (reportStatus === "SUPERVISOR_REVISION_REQUESTED") return "revision";
  if (reportStatus === "SUBMITTED") return "submitted";
  if (reportStatus === "DRAFT") return "not_submitted";
  return "not_submitted";
};

const buildDocuments = (record: CoordinatorStudentRecord): StudentDocument[] => [
  {
    name: "Internship Report",
    status: mapReportStatusToDocumentStatus(record.reportStatus),
    submittedAt:
      record.reportStatus && record.reportStatus !== "DRAFT"
        ? formatSubmittedAt(record.reportSubmittedAt)
        : undefined,
  },
  {
    name: "Result Document",
    status: "not_submitted",
  },
  {
    name: "Report Evaluation",
    status: "not_submitted",
  },
];

const mapRecordToStudent = (record: CoordinatorStudentRecord): StudentRecord => ({
  id: String(record.studentId),
  internshipId: String(record.internshipId),
  name: record.studentName,
  studentNo: record.studentNumber != null ? String(record.studentNumber) : "-",
  company: record.companyName,
  course: record.course,
  status: record.status,
  documents: buildDocuments(record),
});

export default function SupervisorInternsPage() {
  const [search, setSearch] = useState("");
  const [records, setRecords] = useState<StudentRecord[]>([]);
  const [loadError, setLoadError] = useState<string | null>(null);
  const navigate = useNavigate();
  const [complianceStudent, setComplianceStudent] = useState<StudentRecord | null>(null);
  const { internships, fetchInternshipsForSupervisor, isLoading, error } = useInternships();
  const { userId } = useAuth();

  useEffect(() => {
    fetchInternshipsForSupervisor(userId);
  }, [fetchInternshipsForSupervisor, userId]);

  const onOpenReportReview = (
    student: StudentRecord,
    documentName: string,
    submittedAt?: string,
    feedback?: string,
  ) => {
    navigate(`/supervisor/report/${student.internshipId}`);
  };

  const onOpenEvaluationReport = async (internship: any) => {
    try {
      const reportData = await getReport(internship.id, ReportType.INTERN);
      if (reportData.status != "SUPERVISOR_APPROVED") {
        alert("Önce bu stajın raporunu onaylamalısınız!");
      } else {
        navigate(`/supervisor/evaluation/${internship.id}`);
      }
    } catch (err) {
      console.error("Kontrol başarısız", err);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Student List</h1>
        <p className="text-muted-foreground">
          Review Reports and Fill Evaluation Forms.
        </p>
      </div>

      <div className="relative max-w-sm">
        <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
        <Input
          placeholder="Search by name or student no..."
          className="pl-9"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      <Card>
        <CardContent className="pt-6">
          {isLoading ? (
            <div className="flex items-center justify-center gap-3 py-10 text-muted-foreground">
              <Loader2 className="h-5 w-5 animate-spin" />
              Loading student records...
            </div>
          ) : loadError ? (
            <div className="py-10 text-center text-muted-foreground">{loadError}</div>
          ) : internships.length === 0 ? (
            <div className="py-10 text-center text-muted-foreground">
              No student internship records found.
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Student</TableHead>
                  <TableHead>Company</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead className="w-12"></TableHead>
                </TableRow>
              </TableHeader>

              <TableBody>
                {internships.map((internship) => (
                  <TableRow key={internship.id}>
                    <TableCell className="font-medium">{internship.studentName}</TableCell>
                    <TableCell>{internship.companyName}</TableCell>
                    <TableCell>
                      <Badge className={statusStyles[internship.status]}>{internship.status}</Badge>
                    </TableCell>
                    <TableCell>
                      <DropdownMenu>
                        <DropdownMenuTrigger asChild>
                          <Button variant="ghost" size="icon">
                            <MoreHorizontal className="h-4 w-4" />
                          </Button>
                        </DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                          <DropdownMenuItem onClick={() => navigate(`/supervisor/report/${internship.id}`)}>
                            View Internship Report
                          </DropdownMenuItem>
                          <DropdownMenuItem
                            onClick={() => onOpenEvaluationReport(internship)}
                          >
                            Fill Evaluation Form
                          </DropdownMenuItem>
                        </DropdownMenuContent>
                      </DropdownMenu>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

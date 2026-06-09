import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import {
    Tooltip,
    TooltipContent,
    TooltipProvider,
    TooltipTrigger,
} from "@/components/ui/tooltip";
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
import {
    Select,
    SelectContent,
    SelectItem,
    SelectTrigger,
    SelectValue,
} from "@/components/ui/select";
import {
    Pagination,
    PaginationContent,
    PaginationEllipsis,
    PaginationItem,
    PaginationLink,
    PaginationNext,
    PaginationPrevious,
} from "@/components/ui/pagination";
import { Checkbox } from "@/components/ui/checkbox";
import { Label } from "@/components/ui/label";
import { Input } from "@/components/ui/input";
import {
    getCoordinatorStudentRecordsPaged,
    updateInternshipStatus,
    type CoordinatorStudentRecord,
    type CoordinatorStudentPage,
} from "@/api/internshipApi";
import axiosClient from "@/api/axiosClient";
import { Loader2, MoreHorizontal, Search } from "lucide-react";
import { getReport } from "@/api/reportApi";
import { getStudentGraduationEligibility } from "@/api/studentApi";
import { toast } from "sonner";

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
    studentNo: number;
    company: string;
    course: string;
    status: "ONGOING" | "PENDING" | "COMPLETED" | "CANCELLED";
    documents: StudentDocument[];
}

interface CourseOption {
    id: number;
    courseCode: string;
}

const docStatusConfig: Record<DocStatus, { style: string; label: string }> = {
    validated: { style: "bg-green-100 text-green-800 border-green-200 hover:bg-green-100", label: "Validated" },
    submitted: { style: "bg-blue-100 text-blue-800 border-blue-200 hover:bg-blue-100", label: "Submitted" },
    not_submitted: { style: "bg-slate-100 text-slate-600 border-slate-200 hover:bg-slate-100", label: "Not Submitted" },
    late: { style: "bg-red-100 text-red-800 border-red-200 hover:bg-red-100", label: "Late" },
    revision: { style: "bg-amber-100 text-amber-800 border-amber-200 hover:bg-amber-100", label: "Revision" },
};

const statusConfig: Record<StudentRecord["status"], { style: string; label: string }> = {
    COMPLETED: { style: "bg-green-100 text-green-800 border-green-200 hover:bg-green-100", label: "Completed" },
    PENDING: { style: "bg-slate-100 text-slate-600 border-slate-200 hover:bg-slate-100", label: "Pending" },
    CANCELLED: { style: "bg-amber-100 text-amber-800 border-amber-200 hover:bg-amber-100", label: "Cancelled" },
    ONGOING: { style: "bg-blue-100 text-blue-800 border-blue-200 hover:bg-blue-100", label: "Ongoing" },
};

const PAGE_SIZE_OPTIONS = [10, 20, 50] as const;

const buildInitialDocuments = (): StudentDocument[] => [
    { name: "Internship Report", status: "not_submitted" },
    { name: "Internship Evaluation", status: "not_submitted" },
];

const mapRecordToStudent = (record: CoordinatorStudentRecord): StudentRecord => ({
    id: String(record.studentId),
    internshipId: String(record.internshipId),
    name: record.studentName,
    studentNo: record.studentNumber,
    company: record.companyName,
    course: record.course,
    status: record.status,
    documents: buildInitialDocuments(),
});

const mapReportStatusToDocStatus = (
    reportStatus: string | undefined,
    isEvaluation: boolean
): DocStatus => {
    if (reportStatus === "APPROVED") return "validated";
    if (reportStatus === "SUPERVISOR_APPROVED") return "submitted";
    if (reportStatus === "SUBMITTED") return isEvaluation ? "submitted" : "not_submitted";
    if (reportStatus === "SUPERVISOR_REVISION_REQUESTED" || reportStatus === "COORDINATOR_REVISION_REQUESTED") return "revision";
    return "not_submitted";
};

const isViewButtonDisabled = (studentStatus: string, docName: string, docStatus: DocStatus): boolean => {
    if (studentStatus === "ONGOING") return true;
    if (docName === "Internship Report") {
        return docStatus === "not_submitted";
    }
    if (docName === "Internship Evaluation") {
        return docStatus !== "submitted" && docStatus !== "validated";
    }
    return true;
};

const getDocumentTargetPath = (docName: string, internshipId: string): string => {
    const segment = docName === "Internship Evaluation" ? "evaluation-review" : "report-review";
    return `/coordinator/${segment}/${internshipId}`;
};

function buildPageNumbers(currentPage: number, totalPages: number): (number | "ellipsis")[] {
    if (totalPages <= 7) return Array.from({ length: totalPages }, (_, i) => i);
    const pages: (number | "ellipsis")[] = [0];
    if (currentPage > 2) pages.push("ellipsis");

    const start = Math.max(1, currentPage - 1);
    const end = Math.min(totalPages - 2, currentPage + 1);
    for (let i = start; i <= end; i++) pages.push(i);

    if (currentPage < totalPages - 3) pages.push("ellipsis");
    pages.push(totalPages - 1);
    return pages;
}

export default function CoordinatorStudentsPage() {
    const navigate = useNavigate();

    const [search, setSearch] = useState("");
    const [debouncedSearch, setDebouncedSearch] = useState("");
    const [selectedCourses, setSelectedCourses] = useState<string[]>([]);
    const [courses, setCourses] = useState<CourseOption[]>([]);

    const [currentPage, setCurrentPage] = useState(0);
    const [pageSize, setPageSize] = useState<number>(10);
    const [totalPages, setTotalPages] = useState(0);
    const [totalElements, setTotalElements] = useState(0);

    const [records, setRecords] = useState<StudentRecord[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [loadError, setLoadError] = useState<string | null>(null);

    const [complianceStudent, setComplianceStudent] = useState<StudentRecord | null>(null);
    const [modalDocuments, setModalDocuments] = useState<StudentDocument[]>([]);
    const [isDocsLoading, setIsDocsLoading] = useState(false);

    const [eligibilityData, setEligibilityData] = useState<any>(null);
    const [isEligibilityLoading, setIsEligibilityLoading] = useState(false);

    const [isStatusUpdating, setIsStatusUpdating] = useState(false);

    useEffect(() => {
        let isMounted = true;
        const loadCourses = async () => {
            try {
                const response = await axiosClient.get("/api/v1/courses");
                if (!isMounted) return;
                setCourses((response.data as CourseOption[]).map(c => ({ id: c.id, courseCode: c.courseCode })));
            } catch { }
        };
        void loadCourses();
        return () => { isMounted = false; };
    }, []);

    useEffect(() => {
        const timer = setTimeout(() => setDebouncedSearch(search), 300);
        return () => clearTimeout(timer);
    }, [search]);

    useEffect(() => {
        setCurrentPage(0);
    }, [debouncedSearch, selectedCourses, pageSize]);

    useEffect(() => {
        let isMounted = true;
        const loadStudents = async () => {
            setIsLoading(true);
            setLoadError(null);
            try {
                const response: CoordinatorStudentPage = await getCoordinatorStudentRecordsPaged({
                    page: currentPage,
                    size: pageSize,
                    search: debouncedSearch || undefined,
                    courseCodes: selectedCourses.length > 0 ? selectedCourses : undefined,
                });
                if (!isMounted) return;
                setRecords(response.content.map(mapRecordToStudent));
                setTotalPages(response.totalPages);
                setTotalElements(response.totalElements);
            } catch (error) {
                if (!isMounted) return;
                console.error("Failed to load records:", error);
                setLoadError("Student records could not be loaded from the backend.");
            } finally {
                if (isMounted) setIsLoading(false);
            }
        };
        void loadStudents();
        return () => { isMounted = false; };
    }, [currentPage, pageSize, debouncedSearch, selectedCourses]);

    const handleCourseToggle = useCallback((courseCode: string, checked: boolean) => {
        setSelectedCourses(prev =>
            checked ? [...prev, courseCode] : prev.filter(c => c !== courseCode)
        );
    }, []);

    const handleViewDocumentStatus = async (student: StudentRecord) => {
        setComplianceStudent(student);
        setIsDocsLoading(true);
        setIsEligibilityLoading(true);
        setModalDocuments([]);
        setEligibilityData(null);
        try {
            const [internReport, evalReport, eligibilityRes] = await Promise.allSettled([
                getReport(student.internshipId, "INTERN" as any),
                getReport(student.internshipId, "EVALUATION" as any),
                getStudentGraduationEligibility(student.studentNo)
            ]);

            setModalDocuments([
                {
                    name: "Internship Report",
                    status: internReport.status === "fulfilled"
                        ? mapReportStatusToDocStatus(internReport.value.status, false)
                        : "not_submitted",
                },
                {
                    name: "Internship Evaluation",
                    status: evalReport.status === "fulfilled"
                        ? mapReportStatusToDocStatus(evalReport.value.status, true)
                        : "not_submitted",
                }
            ]);
            if (eligibilityRes.status === "fulfilled") {
                setEligibilityData(eligibilityRes.value);
            }
        } catch (error) {
            console.error("Failed fetching report statuses:", error);
        } finally {
            setIsDocsLoading(false);
            setIsEligibilityLoading(false);
        }
    };

    const handleStatusChange = async (newStatus: "COMPLETED" | "CANCELLED") => {
        if (!complianceStudent) return;

        setIsStatusUpdating(true);
        try {
            await updateInternshipStatus(complianceStudent.internshipId, newStatus);

            setRecords(prev => prev.map(rec =>
                rec.internshipId === complianceStudent.internshipId
                    ? { ...rec, status: newStatus.toLowerCase() as any }
                    : rec
            ));

            setComplianceStudent(null);
            setModalDocuments([]);
            setEligibilityData(null);
            toast.success("Staj başarıyla değerlendirildi!")
        } catch (error) {
            console.error("Failed to update internship status via PATCH:", error);
            toast.error("Staj değerlendirme başarısız!")
        } finally {
            setIsStatusUpdating(false);
        }
    };

    const areAllDocsApproved = modalDocuments.length === 2 && modalDocuments.every(doc => doc.status === "validated");
    const isInternshipActive = complianceStudent?.status === "ONGOING" || complianceStudent?.status === "PENDING";

    const pageNumbers = buildPageNumbers(currentPage, totalPages);
    const startRecord = totalElements === 0 ? 0 : currentPage * pageSize + 1;
    const endRecord = Math.min((currentPage + 1) * pageSize, totalElements);

    return (
        <div className="space-y-6">
            <div>
                <h1 className="text-2xl font-bold">Student List</h1>
                <p className="text-muted-foreground">Monitor document submission compliance and send feedback.</p>
            </div>

            <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:flex-wrap">
                <div className="relative max-w-sm">
                    <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                    <Input
                        id="student-search"
                        placeholder="Search by name, student no, or email..."
                        className="pl-9"
                        value={search}
                        onChange={(e) => setSearch(e.target.value)}
                    />
                </div>

                {courses.length > 0 && (
                    <div className="flex items-center gap-3 flex-wrap">
                        <span className="text-sm font-medium text-muted-foreground">Courses:</span>
                        {courses.map((course) => (
                            <div key={course.id} className="flex items-center gap-1.5">
                                <Checkbox
                                    id={`course-${course.courseCode}`}
                                    checked={selectedCourses.includes(course.courseCode)}
                                    onCheckedChange={(checked) => handleCourseToggle(course.courseCode, checked === true)}
                                />
                                <Label htmlFor={`course-${course.courseCode}`} className="text-sm cursor-pointer">
                                    {course.courseCode}
                                </Label>
                            </div>
                        ))}
                    </div>
                )}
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
                    ) : records.length === 0 ? (
                        <div className="py-10 text-center text-muted-foreground">No student internship records found.</div>
                    ) : (
                        <Table>
                            <TableHeader>
                                <TableRow>
                                    <TableHead>Student</TableHead>
                                    <TableHead>Student No.</TableHead>
                                    <TableHead>Company</TableHead>
                                    <TableHead>Course</TableHead>
                                    <TableHead>Status</TableHead>
                                    <TableHead className="w-12"></TableHead>
                                </TableRow>
                            </TableHeader>
                            <TableBody>
                                {records.map((student) => (
                                    <TableRow key={student.internshipId}>
                                        <TableCell className="font-medium">{student.name}</TableCell>
                                        <TableCell>{student.studentNo}</TableCell>
                                        <TableCell>{student.company}</TableCell>
                                        <TableCell>{student.course}</TableCell>
                                        <TableCell>
                                            <Badge className={`${statusConfig[student.status].style} font-medium shadow-sm px-2.5 py-0.5 rounded-full`}>
                                                {statusConfig[student.status].label}
                                            </Badge>
                                        </TableCell>
                                        <TableCell>
                                            <DropdownMenu>
                                                <DropdownMenuTrigger asChild>
                                                    <Button variant="ghost" size="icon">
                                                        <MoreHorizontal className="h-4 w-4" />
                                                    </Button>
                                                </DropdownMenuTrigger>
                                                <DropdownMenuContent align="end">
                                                    <DropdownMenuItem onClick={() => handleViewDocumentStatus(student)}>
                                                        View Document Status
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

            {!isLoading && !loadError && totalPages > 0 && (
                <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                    <div className="flex items-center gap-3 text-sm text-muted-foreground">
                        <span>Showing {startRecord}–{endRecord} of {totalElements} records</span>
                        <div className="flex items-center gap-1.5">
                            <span>Rows:</span>
                            <Select value={String(pageSize)} onValueChange={(val) => setPageSize(Number(val))}>
                                <SelectTrigger className="h-8 w-[70px]" id="page-size-select">
                                    <SelectValue />
                                </SelectTrigger>
                                <SelectContent>
                                    {PAGE_SIZE_OPTIONS.map((opt) => (
                                        <SelectItem key={opt} value={String(opt)}>{opt}</SelectItem>
                                    ))}
                                </SelectContent>
                            </Select>
                        </div>
                    </div>

                    {totalPages > 1 && (
                        <Pagination>
                            <PaginationContent>
                                <PaginationItem>
                                    <PaginationPrevious
                                        onClick={() => setCurrentPage((p) => Math.max(0, p - 1))}
                                        className={currentPage === 0 ? "pointer-events-none opacity-50" : "cursor-pointer"}
                                    />
                                </PaginationItem>
                                {pageNumbers.map((p, idx) =>
                                    p === "ellipsis" ? (
                                        <PaginationItem key={`ellipsis-${idx}`}><PaginationEllipsis /></PaginationItem>
                                    ) : (
                                        <PaginationItem key={p}>
                                            <PaginationLink isActive={p === currentPage} onClick={() => setCurrentPage(p)} className="cursor-pointer">
                                                {p + 1}
                                            </PaginationLink>
                                        </PaginationItem>
                                    )
                                )}
                                <PaginationItem>
                                    <PaginationNext
                                        onClick={() => setCurrentPage((p) => Math.min(totalPages - 1, p + 1))}
                                        className={currentPage === totalPages - 1 ? "pointer-events-none opacity-50" : "cursor-pointer"}
                                    />
                                </PaginationItem>
                            </PaginationContent>
                        </Pagination>
                    )}
                </div>
            )}

            <Dialog open={!!complianceStudent} onOpenChange={(open) => { if (!open) { setComplianceStudent(null); setModalDocuments([]); setEligibilityData(null); } }}>
                <DialogContent className="max-w-lg">
                    <DialogHeader>
                        <DialogTitle>Document Status: {complianceStudent?.name}</DialogTitle>
                    </DialogHeader>

                    {!isEligibilityLoading && eligibilityData && (
                        <Card className={`border ${eligibilityData.eligibleForGraduation ? 'bg-green-50/50 border-green-200' : 'bg-blue-50/40 border-blue-200'} p-4 rounded-lg`}>
                            <div className="flex items-center justify-between mb-3 border-b pb-2">
                                <h4 className="text-sm font-bold text-slate-800">Graduation Progress Tracker</h4>
                                <Badge className={`${eligibilityData.eligibleForGraduation ? 'bg-green-600' : 'bg-blue-600'} text-white font-medium normal-case`}>
                                    {eligibilityData.eligibleForGraduation ? 'Eligible' : 'In Progress'}
                                </Badge>
                            </div>
                            <div className="space-y-2.5">
                                {eligibilityData.rules?.map((rule: any, i: number) => (
                                    <div key={i} className="flex items-start gap-2 text-xs">
                                        <span className="mt-0.5">{rule.passed ? '🟢' : '🔵'}</span>
                                        <div>
                                            <p className="font-semibold text-slate-700">{rule.name}</p>
                                            <p className="text-muted-foreground">{rule.message}</p>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </Card>
                    )}

                    {isDocsLoading ? (
                        <div className="flex items-center justify-center gap-3 py-10 text-muted-foreground">
                            <Loader2 className="h-5 w-5 animate-spin text-primary" />
                            Fetching fresh report statuses from database...
                        </div>
                    ) : complianceStudent && modalDocuments.length > 0 ? (
                        <div className="space-y-3">
                            {modalDocuments.map((doc) => {
                                const disabled = isViewButtonDisabled(complianceStudent.status, doc.name, doc.status);
                                const targetPath = getDocumentTargetPath(doc.name, complianceStudent.internshipId);

                                return (
                                    <div key={doc.name} className="flex items-center justify-between border rounded-lg p-3 bg-white shadow-sm">
                                        <div>
                                            <p className="font-medium text-sm text-slate-800">{doc.name}</p>
                                        </div>
                                        <div className="flex items-center gap-2">
                                            <Badge className={`${docStatusConfig[doc.status].style} font-semibold px-2.5 py-0.5 rounded-full text-xs shadow-sm`}>
                                                {docStatusConfig[doc.status].label}
                                            </Badge>
                                            <Button
                                                size="sm"
                                                variant="outline"
                                                disabled={disabled}
                                                onClick={() => {
                                                    setComplianceStudent(null);
                                                    navigate(targetPath, { state: { student: complianceStudent, documentName: doc.name } });
                                                }}
                                            >
                                                View Document
                                            </Button>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    ) : (
                        <div className="py-6 text-center text-sm text-muted-foreground">Rapor bilgileri alınamadı.</div>
                    )}
                    {complianceStudent && (
                        <div className="flex items-center justify-between border-t pt-4 mt-4 gap-3">
                            <Button
                                variant="destructive"
                                size="sm"
                                disabled={isStatusUpdating || !isInternshipActive}
                                onClick={() => handleStatusChange("CANCELLED")}
                                className="px-4 font-semibold"
                            >
                                {isStatusUpdating ? <Loader2 className="h-4 w-4 animate-spin" /> : "Reject & Cancel"}
                            </Button>

                            <div className="flex items-center gap-2">
                                <TooltipProvider delayDuration={200}>
                                    <Tooltip>
                                        <TooltipTrigger asChild>
                                            <div className="inline-block">
                                                <Button
                                                    variant="default"
                                                    size="sm"
                                                    disabled={!areAllDocsApproved || isStatusUpdating || !isInternshipActive}
                                                    onClick={() => handleStatusChange("COMPLETED")}
                                                    className="bg-green-600 hover:bg-green-700 text-white px-5 font-semibold shadow-sm disabled:pointer-events-none"
                                                >
                                                    {isStatusUpdating ? <Loader2 className="h-4 w-4 animate-spin" /> : "Approve & Complete"}
                                                </Button>
                                            </div>
                                        </TooltipTrigger>

                                        {!areAllDocsApproved && isInternshipActive && (
                                            <TooltipContent className="bg-slate-900 text-white border-none shadow-md px-3 py-1.5 text-xs rounded-md max-w-xs">
                                                <p className="font-medium">Requires all documents to be Validated before final approval.</p>
                                            </TooltipContent>
                                        )}
                                    </Tooltip>
                                </TooltipProvider>
                            </div>
                        </div>
                    )}
                </DialogContent>
            </Dialog>
        </div>
    );
}
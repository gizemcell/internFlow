import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { AlertCircle, ArrowLeft } from "lucide-react";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { ScrollArea } from "@/components/ui/scroll-area";
import { useReport } from "@/contexts/ReportContext";
import { useFeedback } from "@/contexts/FeedbackContext";
import { useParams } from "react-router-dom";
import { getInternshipDetail } from "@/api/internshipApi";
import { submitFeedback } from "@/api/feedbackApi";
import { toast } from "sonner";

interface ReportReviewPageProps {
    role: 'SUPERVISOR' | 'COORDINATOR';
}

export default function ReportReviewPage({ role }: ReportReviewPageProps) {
    const { internshipId } = useParams<{ internshipId: string }>();
    const [feedback, setFeedback] = useState("");
    const { fullReport, fetchReport, isLoading } = useReport();
    const { approveReport, requestRevision } = useFeedback();
    const navigate = useNavigate();
    const [feedbackError, setFeedbackError] = useState(false);
    const [internshipDetails, setInternshipDetails] = useState<any>(null);
    const [isVisible, setIsVisible] = useState(true);
    console.log(internshipId)

    useEffect(() => {
        const loadData = async () => {
            if (internshipId) {
                await fetchReport(internshipId, "INTERN");

                try {
                    const details = await getInternshipDetail(internshipId);
                    setInternshipDetails(details);
                } catch (error) {
                    console.error("Detaylar yüklenirken hata oluştu:", error);
                }
            }
        };

        loadData();
    }, [internshipId]);

    const handleAction = async (action: 'APPROVE' | 'REVISION') => {
        if (!fullReport) return;

        try {

            let status: "APPROVED" | "SUPERVISOR_REVISION_REQUESTED" | "COORDINATOR_REVISION_REQUESTED";

            if (action === 'APPROVE') {
                status = "APPROVED";
            } else {
                status = role === 'SUPERVISOR'
                    ? "SUPERVISOR_REVISION_REQUESTED"
                    : "COORDINATOR_REVISION_REQUESTED";
            }

            await submitFeedback(fullReport.id, feedback, status);

            setIsVisible(false);
            toast.success("Rapor başarıyla değerlendirildi!")

        } catch (err) {
            console.error("Action failed", err);
            toast.error("Rapor değerlendirme başarısız!")
        }
    };

    const canViewReport = () => {
        if (!fullReport || !internshipDetails) return false;

        if (role === 'SUPERVISOR') {
            // Supervisor can see the report if it is not in draft state
            return fullReport.status !== "DRAFT";
        }

        if (role === 'COORDINATOR') {
            // Coordinator can only see either supervisor approved, approved or pending revision reports
            return ["SUPERVISOR_APPROVED", "APPROVED", "REVISION_REQUESTED"].includes(fullReport.status);
        }

        return false;
    };

    const getBackRoute = () => {
        const path = location.pathname;

        if (path.includes("/supervisor")) {
            return "/supervisor";
        }
        if (path.includes("/coordinator")) {
            return "/coordinator/students";
        }
    };

    if (!canViewReport()) {
        return (
            <div className="flex items-center justify-center h-[60vh]">
                <Card className="max-w-md w-full"><CardContent className="pt-6 text-center"><p className="text-muted-foreground">Report Not Delivered</p><p className="text-sm text-muted-foreground mt-1">The student has not yet submitted their internship report.</p></CardContent></Card>
            </div>
        );
    }

    return (
        <div className="space-y-6 max-w-3xl mx-auto">
            <div className="border-b pb-4">
                <Button
                    variant="ghost"
                    onClick={() => navigate(getBackRoute())}
                    className="p-0 h-auto hover:bg-transparent text-muted-foreground flex items-center gap-1 text-xs mb-3 transition-colors hover:text-foreground"
                >
                    <ArrowLeft className="w-3.5 h-3.5" /> Back to Student List
                </Button>
                <div>
                    <h1 className="text-2xl font-bold">Student Report</h1>
                    <div className="flex items-center gap-2 mt-1">
                        <Badge variant="secondary">{internshipDetails.studentName}</Badge>
                        <Badge variant="outline">{internshipDetails.companyName}</Badge>
                    </div>
                </div>

                <Card>
                    <CardContent className="pt-6">
                        <ScrollArea>
                            <div className="space-y-6">
                                {fullReport.reportSections
                                    .slice()
                                    .sort((a, b) => {
                                        return a.section.sectionNumber.localeCompare(b.section.sectionNumber, undefined, {
                                            numeric: true,
                                            sensitivity: 'base'
                                        });
                                    })
                                    .map((s) => {
                                        return (
                                            <div key={s.section.sectionNumber} className="border-b pb-6 last:border-0">
                                                <h3 className="font-semibold text-lg mb-3 text-slate-800 border-l-4 border-blue-500 pl-3">
                                                    {s.section.sectionNumber}. {s.section.title}
                                                </h3>

                                                <div
                                                    className="text-muted-foreground leading-relaxed prose prose-slate max-w-none"
                                                    dangerouslySetInnerHTML={{ __html: s.content || "<i>Bu bölüm boş bırakılmış.</i>" }}
                                                />
                                            </div>
                                        )
                                    })}
                            </div>
                        </ScrollArea>
                    </CardContent>
                </Card>

                {isVisible && ((role === 'SUPERVISOR' && !["SUPERVISOR_APPROVED", "APPROVED"].includes(fullReport.status)) || (role === 'COORDINATOR' && fullReport.status === "SUPERVISOR_APPROVED")) && (
                    <Card>
                        <CardHeader><CardTitle className="text-base">Send Feedback</CardTitle></CardHeader>
                        <CardContent className="space-y-4">
                            {feedbackError && (
                                <div className="flex items-center gap-2 rounded-md bg-destructive/10 p-3 text-sm text-destructive">
                                    <AlertCircle className="h-4 w-4" /> Please provide a reason for rejection.
                                </div>
                            )}
                            <div className="space-y-2">
                                <Label>Feedback / Assessment</Label>
                                <Textarea rows={4} value={feedback} onChange={(e) => { setFeedback(e.target.value); setFeedbackError(false); }} className={feedbackError ? "border-destructive" : ""} placeholder="Enter your evaluation comments..." />
                            </div>
                            <div className="flex justify-end gap-3">
                                <Button variant="destructive" onClick={() => handleAction('REVISION')}>Reject</Button>
                                <Button className="bg-success hover:bg-success/90 text-success-foreground" onClick={() => handleAction('APPROVE')}>Confirmed</Button>
                            </div>
                        </CardContent>
                    </Card>
                )}
            </div>
        </div>
    );
}
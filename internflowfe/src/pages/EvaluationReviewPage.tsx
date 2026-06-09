import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Loader2, FileText, ArrowLeft, Check } from "lucide-react";
import { useReport } from "@/contexts/ReportContext";
import { getInternshipDetail } from "@/api/internshipApi";
import { approveReportCoordinator, getTemplateByReportType, ReportType } from "@/api/reportApi";
import { useLocation, useNavigate } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { toast } from "sonner"

export default function EvaluationReviewPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { internshipId } = useParams<{ internshipId: string }>();
  const { fullReport, fetchReport } = useReport();
  const [internshipDetails, setInternshipDetails] = useState<any>(null);
  const [reportTemplate, setReportTemplate] = useState<any>(null);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [isLoading, setIsLoading] = useState(true);
  const [isApproving, setIsApproving] = useState(false);

  const isCoordinator = location.pathname.includes("/coordinator");

  useEffect(() => {
    const loadAllData = async () => {
      setIsLoading(true);
      if (internshipId) {
        try {
          const [details, template] = await Promise.all([
            getInternshipDetail(internshipId),
            getTemplateByReportType(ReportType.EVALUATION)
          ]);
          setInternshipDetails(details);
          setReportTemplate(template);
          await fetchReport(internshipId, "EVALUATION");
        } catch (error) {
          console.error("Veriler yüklenirken hata oluştu:", error);
        } finally {
          setIsLoading(false);
        }
      }
    };
    loadAllData();
  }, [internshipId]);

  useEffect(() => {
    if (fullReport?.reportSections) {
      const initialAnswers: Record<string, string> = {};
      fullReport.reportSections.forEach((s: any) => {
        initialAnswers[s.id] = s.content || "";
      });
      setAnswers(initialAnswers);
    }
  }, [fullReport]);

  const getBackRoute = () => {
    const path = location.pathname;

    if (path.includes("/supervisor")) {
      return "/supervisor";
    }
    if (path.includes("/coordinator")) {
      return "/coordinator/students";
    }
  };

  const handleApproveReport = async () => {
    if (!fullReport || !fullReport.id) return;

    setIsApproving(true);
    try {
      await approveReportCoordinator(fullReport.id);
      toast.success("Rapor başarıyla onaylandı!")
      navigate(getBackRoute());
    } catch (error) {
      console.error("Rapor onaylanırken hata oluştu:", error);
      toast.error("Rapor onaylanırken bir hata oluştu!")
    } finally {
      setIsApproving(false);
    }
  };

  const isAlreadyApproved = fullReport?.status === "APPROVED";

  if (isLoading) {
    return (
      <div className="flex justify-center items-center h-64">
        <Loader2 className="w-8 h-8 animate-spin text-primary" />
      </div>
    );
  }

  return (
    <div className="space-y-6 max-w-3xl mx-auto pb-10">
      <div className="border-b pb-4">
        <Button
          variant="ghost"
          onClick={() => navigate(getBackRoute())}
          className="p-0 h-auto hover:bg-transparent text-muted-foreground flex items-center gap-1 text-xs mb-3 transition-colors hover:text-foreground"
        >
          <ArrowLeft className="w-3.5 h-3.5" /> Back to List
        </Button>
        <div className="flex justify-between items-center border-b pb-4">
          <div>
            <h1 className="text-2xl font-bold flex items-center gap-2">
              <FileText className="w-6 h-6" />
              Report Evaluation (Review)
            </h1>
            <Badge variant="secondary" className="mt-2 text-base">
              {internshipDetails?.studentName || "Öğrenci Adı"}
            </Badge>
          </div>
          <Badge variant="outline" className="bg-blue-50 text-blue-700 border-blue-200">
            Salt Okunur Mod
          </Badge>
        </div>

        {fullReport?.reportSections
          .slice()
          .sort(sortBySectionNumber)
          .map((c: any) => {
            const sectionNumber = c.section.sectionNumber;
            const parts = sectionNumber.split('.');
            let isVisible = true;

            if (parts.length > 2) {
              const parentNumber = parts.slice(0, -1).join('.');
              const parentSection = fullReport.reportSections.find(
                (rs: any) => rs.section.sectionNumber === parentNumber
              );

              if (parentSection) {
                const parentAnswer = answers[parentSection.id];
                if (parentAnswer !== "1" && parentAnswer !== "YES") {
                  isVisible = false;
                }
              }
            }

            if (!isVisible) return null;

            const currentTemplate = reportTemplate
              ?.slice()
              .sort(sortBySectionNumber)
              .find((t: any) => t.sectionNumber === c.section.sectionNumber);

            const answerValue = answers[c.id];

            return (
              <Card key={c.id} className="overflow-hidden shadow-sm">
                <CardHeader className="bg-muted/30 pb-3">
                  <CardTitle className="text-md leading-relaxed">
                    <span className="font-bold mr-2">{c.section.sectionNumber}.</span>
                    {c.section.title}
                  </CardTitle>
                </CardHeader>
                <CardContent className="pt-4">
                  {(c.section.questionType === "RADIO" || c.section.questionType === "CHECKBOX") && (
                    <div className="bg-muted/50 p-3 rounded-md border text-sm font-medium">
                      {currentTemplate?.options?.map((opt: any) => {
                        const isSelected = String(opt.value) === answerValue;
                        if (!isSelected) return null;
                        return (
                          <div key={opt.value} className="flex items-center text-primary">
                            <span className="w-2 h-2 rounded-full bg-primary mr-2"></span>
                            {opt.label}
                          </div>
                        );
                      })}
                      {!answerValue && <span className="text-muted-foreground italic">Cevaplanmamış</span>}
                    </div>
                  )}

                  {c.section.questionType === "TEXT" && (
                    <div className="bg-muted/50 p-4 rounded-md border min-h-[80px] whitespace-pre-wrap text-sm">
                      {answerValue ? answerValue : <span className="text-muted-foreground italic">Cevaplanmamış veya boş bırakılmış.</span>}
                    </div>
                  )}

                </CardContent>
              </Card>
            );
          })}
        {isCoordinator && !isAlreadyApproved && (
          <div className="flex items-center justify-end border-t pt-6 mt-8">
            <Button
              onClick={handleApproveReport}
              disabled={isApproving}
              className="bg-green-600 hover:bg-green-700 text-white font-semibold shadow-md px-6 py-2 flex items-center gap-2 transition-all rounded-md"
            >
              {isApproving ? (
                <Loader2 className="w-4 h-4 animate-spin" />
              ) : (
                <Check className="w-4 h-4" />
              )}
              Approve Evaluation Form
            </Button>
          </div>
        )}
      </div>
    </div>
  );
}

const sortBySectionNumber = (a: any, b: any) => {
  const numA = a.section?.sectionNumber || a.sectionNumber;
  const numB = b.section?.sectionNumber || b.sectionNumber;

  return numA.localeCompare(numB, undefined, {
    numeric: true,
    sensitivity: 'base'
  });
};
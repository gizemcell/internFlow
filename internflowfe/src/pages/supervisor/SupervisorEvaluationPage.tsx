import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { RadioGroup, RadioGroupItem } from "@/components/ui/radio-group";
import { Save, CheckCircle, ChevronRight, Loader2, ArrowLeft } from "lucide-react";
import { AlertCircle } from "lucide-react";
import { ScrollArea } from "@/components/ui/scroll-area";
import { useReport } from "@/contexts/ReportContext";
import { useInternships } from "@/contexts/InternshipContext";
import { getInternshipDetail } from "@/api/internshipApi";
import { useNavigate } from "react-router-dom";
import { getTemplateByReportType, ReportType } from "@/api/reportApi";
import { toast } from "sonner"

export default function SupervisorEvaluationPage() {
  const { internshipId } = useParams<{ internshipId: string }>();
  const { fullReport, fetchReport, isSaving, saveReportBulk, submitReport } = useReport();
  const navigate = useNavigate();
  const [internshipDetails, setInternshipDetails] = useState<any>(null);
  const [reportTemplate, setReportTemplate] = useState<any>(null);
  const [ratings, setRatings] = useState<Record<string, string>>({});
  const [feedback, setFeedback] = useState("");
  const [errors, setErrors] = useState<string[]>([]);
  const [answers, setAnswers] = useState<Record<string, string>>({});

  useEffect(() => {
    const loadData = async () => {
      if (internshipId) {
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

  useEffect(() => {
    const loadData = async () => {
      const templateReport = await getTemplateByReportType(ReportType.EVALUATION);
      setReportTemplate(templateReport);
    }
    loadData();
  }, [])

  useEffect(() => {
    const loadData = async () => {
      await fetchReport(internshipId, "EVALUATION")
    }
    loadData();
  }, [internshipId])

  useEffect(() => {
    if (fullReport?.reportSections) {
      const initialAnswers: Record<string, string> = {};
      fullReport.reportSections.forEach((s: any) => {
        initialAnswers[s.id] = s.content || "";
      });
      setAnswers(initialAnswers);
    }
  }, [fullReport]);

  useEffect(() => {
    if (fullReport?.status === "SUBMITTED") {
      navigate(`/supervisor/evaluation-review/${internshipId}`, { replace: true });
    }
  }, [fullReport, navigate, internshipId]);

  const handleSubmit = async () => {
    try {
      await handleSave();
      await submitReport(fullReport.id);
      toast.success("Rapor başarıyla gönderildi!");
    } catch (error) {
      toast.error("Rapor gönderilemedi!")
      console.error("Submit süreci başarısız:", error);
    }
  }

  const handleSave = async () => {
    try {
      await saveReportBulk(answers);
    } catch (error) {
      console.error("Kaydetme sırasında hata:", error);
      alert("Kaydedilemedi. Lütfen bağlantınızı kontrol edip tekrar deneyin.");
    }
  }

  const handleParentChange = (id: any, sectionNumber: string, newValue: string) => {
    setAnswers((prev) => {
      const nextAnswers = { ...prev, [id]: newValue };

      if (newValue !== "1" && newValue !== "YES") {
        fullReport?.reportSections.forEach((rs) => {
          if (rs.section.sectionNumber.startsWith(`${sectionNumber}.`)) {
            nextAnswers[rs.id] = "";
          }
        });
      }
      return nextAnswers;
    });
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

  return (
    <div className="space-y-6 max-w-3xl mx-auto">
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
          <h1 className="text-2xl font-bold">Internship Evaluation</h1>
          <Badge variant="secondary" className="mt-1">{internshipDetails?.studentName}</Badge>
        </div>
      </div>

      {errors.length > 0 && (
        <div className="flex items-center gap-2 rounded-md bg-destructive/10 p-3 text-sm text-destructive">
          <AlertCircle className="h-4 w-4" /> Please rate all criteria before submitting.
        </div>
      )}

      {fullReport?.reportSections
        .slice()
        .sort(sortBySectionNumber)
        .map((c) => {
          const sectionNumber = c.section.sectionNumber;
          const parts = sectionNumber.split('.');
          let isVisible = true;

          if (parts.length > 2) {
            const parentNumber = parts.slice(0, -1).join('.');

            const parentSection = fullReport.reportSections.find(
              (rs) => rs.section.sectionNumber === parentNumber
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
          return (
            <Card key={c.id}>
              <CardHeader>
                <CardTitle>
                  {c.section.title}
                </CardTitle>
              </CardHeader>
              <CardContent>
                {(c.section.questionType === "RADIO" || c.section.questionType === "CHECKBOX") && (
                  <RadioGroup
                    value={answers[c.id] || ""}
                    onValueChange={(val) => handleParentChange(c.id, c.section.sectionNumber, val)}>
                    <div className="flex flex-wrap gap-4">
                      {currentTemplate?.options?.map((opt: any) => (
                        <div key={opt.value} className="flex items-center space-x-2">
                          <RadioGroupItem value={String(opt.value)} id={`${c.id}-${opt.value}`} />
                          <Label htmlFor={`${c.id}-${opt.value}`} className="font-normal cursor-pointer">
                            {opt.label}
                          </Label>
                        </div>
                      ))}
                    </div>
                  </RadioGroup>
                )}
                {c.section.questionType === "TEXT" && (
                  <Textarea rows={4} onChange={(val) => setAnswers(prev => ({ ...prev, [c.id]: val.target.value }))} placeholder={c.section.question} value={answers[c.id] || ""} />
                )}
              </CardContent>
            </Card>
          )
        })}

      <div className="flex gap-2 justify-end">
        <Button variant="outline" size="sm" onClick={handleSave} disabled={isSaving}>
          {isSaving ? <Loader2 className="w-4 h-4 mr-2 animate-spin" /> : <Save className="w-4 h-4 mr-2" />}
          {isSaving ? "Saving..." : "Save Draft"}
        </Button>
        <Button size="sm" className="bg-green-600 hover:bg-green-700" onClick={handleSubmit} disabled={isSaving}>
          {isSaving ? <Loader2 className="w-4 h-4 mr-2 animate-spin" /> : <CheckCircle className="w-4 h-4 mr-2" />}
          {isSaving ? "Submitting..." : "Submit"}
        </Button>
      </div>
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
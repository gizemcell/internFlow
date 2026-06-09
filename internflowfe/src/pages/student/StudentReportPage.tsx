import { useState, useMemo, useEffect } from "react";
import ReactQuill, { Quill } from "react-quill";
import "react-quill/dist/quill.snow.css";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { useParams, useNavigate } from "react-router-dom";
import { Save, CheckCircle, ChevronRight, Loader2 } from "lucide-react";
import { useReport } from "@/contexts/ReportContext";
import { ImageActions } from '@xeger/quill-image-actions';
import { ImageFormats } from '@xeger/quill-image-formats';
import { MessageSquareQuote } from "lucide-react";
import { useFeedback } from "@/contexts/FeedbackContext";
import { toast } from "sonner"

Quill.register('modules/imageActions', ImageActions);
Quill.register('modules/imageFormats', ImageFormats);

export default function StudentReportPage() {
  const { id: internshipId } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [activeId, setActiveId] = useState<number | null>(null);
  const {
    fullReport,
    reportData,
    setReportData,
    saveReportSection,
    fetchReport,
    submitReport,
    isSaving,
    isLoading: isReportLoading
  } = useReport();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const { feedbacks, fetchFeedbacks, isLoading: isFeedbackLoading } = useFeedback();

  useEffect(() => {
    if (internshipId) {
      fetchReport(internshipId, "INTERN");
    }
  }, [internshipId, fetchReport]);

  useEffect(() => {
    if (fullReport?.reportSections?.length && activeId === null) {
      setActiveId(fullReport.reportSections[0].id);
    }
  }, [fullReport, activeId]);

  const latestFeedback = useMemo(() => {
    if (!feedbacks || feedbacks.length === 0) return null;
    return feedbacks[feedbacks.length - 1];
  }, [feedbacks]);


  // --- KRİTİK DEĞİŞİKLİK: Read Only Kontrolü ---
  // Sadece DRAFT veya REVISION_REQUESTED ise editleyebilir. 
  // Diğer durumlarda (SUBMITTED, APPROVED, REJECTED) read-only olur.
  const isReadOnly = useMemo(() => {
    if (!fullReport) return true;
    const editableStatuses = ["DRAFT", "COORDINATOR_REVISION_REQUESTED", "SUPERVISOR_REVISION_REQUESTED"];
    return !editableStatuses.includes(fullReport.status);
  }, [fullReport]);

  const currentSectionData = useMemo(() => {
    return fullReport?.reportSections.find(rs => rs.id === activeId);
  }, [fullReport, activeId]);

  // Editör modülleri (Read-only durumunda toolbar'ı gizlemek isteyebilirsin)
  const modules = useMemo(() => ({
    imageActions: {},
    imageFormats: {},
    toolbar: isReadOnly ? false : [
      [{ 'header': [1, 2, false] }],
      ['bold', 'italic', 'underline'],
      [{ 'list': 'ordered' }, { 'list': 'bullet' }],
      ['code-block', 'clean', "image"],
    ],
  }), [isReadOnly]);

  const formats = [
    'header', 'bold', 'italic', 'underline', 'list', 'bullet',
    'link', 'image', 'align', 'float', 'code-block'
  ];

  const handleSave = async () => {
    if (isReadOnly) return;
    if (currentSectionData) {
      const content = reportData[activeId] || "";
      await saveReportSection(activeId, content);
    }
  };

  const handleSubmit = async () => {
    if (!fullReport?.id || isReadOnly) return;
    setIsSubmitting(true);
    try {
      await handleSave();
      await submitReport(fullReport.id);
      toast.success("Rapor başarıyla gönderildi!");
      navigate("/student");
    } catch (error) {
      toast.error("Rapor onaylanırken bir hata oluştu!", {
        className: "bg-red-50 text-red-950 border border-red-200",
      });
    } finally {
      setIsSubmitting(false);
    }
  };

  if (isReportLoading) return <div className="flex justify-center mt-20"><Loader2 className="animate-spin" /></div>;

  return (
    <div className="max-w-6xl mx-auto p-4 space-y-4">
      {/* Top bar */}
      <div className="flex justify-between items-center border-b pb-4">
        <div>
          <Button variant="ghost" onClick={() => navigate("/student")} className="p-0 h-auto hover:bg-transparent text-muted-foreground">
            ← Back to Internships
          </Button>
          <div className="flex items-center gap-3">
            <h1 className="text-xl font-bold">Internship Report Editor</h1>
            {fullReport && (
              <Badge variant={isReadOnly ? "secondary" : "default"}>
                Status: {fullReport.status.replace("_", " ")}
              </Badge>
            )}
          </div>
        </div>

        {/* Read-only ise butonları gizle veya devre dışı bırak */}
        {!isReadOnly && (
          <div className="flex gap-2">
            <Button variant="outline" size="sm" onClick={handleSave} disabled={isSaving || isSubmitting}>
              {isSaving ? <Loader2 className="w-4 h-4 mr-2 animate-spin" /> : <Save className="w-4 h-4 mr-2" />}
              {isSaving ? "Saving..." : "Save Draft"}
            </Button>
            <Button size="sm" className="bg-green-600 hover:bg-green-700" onClick={handleSubmit} disabled={isSubmitting || isSaving}>
              {isSubmitting ? <Loader2 className="w-4 h-4 mr-2 animate-spin" /> : <CheckCircle className="w-4 h-4 mr-2" />}
              {isSubmitting ? "Submitting..." : "Submit"}
            </Button>
          </div>
        )}
      </div>

      {/* --- YENİ: Revizyon Notu Alanı --- */}
      {(fullReport?.status === "COORDINATOR_REVISION_REQUESTED" || fullReport?.status === "SUPERVISOR_REVISION_REQUESTED") && latestFeedback && (
        <Card className="border-amber-200 bg-amber-50 shadow-sm animate-in fade-in slide-in-from-top-2">
          <CardContent className="p-4 flex gap-4 items-start">
            <div className="bg-amber-100 p-2 rounded-full text-amber-700 mt-1">
              <MessageSquareQuote className="w-5 h-5" />
            </div>
            <div className="flex-1">
              <div className="flex justify-between items-center mb-1">
                <h4 className="font-bold text-amber-900 text-sm uppercase tracking-tight">
                  Coordinator's Feedback
                </h4>
                <span className="text-[10px] text-amber-600 font-semibold bg-amber-100/50 px-2 py-0.5 rounded">
                  {new Date(latestFeedback.createdAt).toLocaleString('tr-TR')}
                </span>
              </div>
              <p className="text-amber-800 text-sm leading-relaxed font-medium">
                {latestFeedback.message}
              </p>
            </div>
          </CardContent>
        </Card>
      )}

      <div className="grid grid-cols-12 gap-6 h-[75vh]">
        {/* Sidebar */}
        <aside className="col-span-3 border rounded-lg p-2 overflow-y-auto bg-slate-50/50">
          <h3 className="text-xs font-semibold text-slate-500 uppercase px-3 py-2">Report Sections</h3>
          {fullReport?.reportSections
            .slice()
            .sort((a, b) =>
              a.section.sectionNumber.localeCompare(b.section.sectionNumber, undefined, {
                numeric: true,
                sensitivity: 'base'
              })
            )
            .map((s) => (
              <button
                key={s.id}
                type="button"
                onClick={async () => {
                  if (activeId === s.id) return;

                  if (!isReadOnly) {
                    await handleSave();
                  }
                  setActiveId(s.id)
                }}
                className={`w-full flex items-center justify-between px-3 py-2.5 text-sm rounded-md transition-all mb-1 ${activeId === s.id ? "bg-white shadow-sm border text-blue-600 font-medium" : "text-slate-600 hover:bg-slate-100"
                  }`}
              >
                <span className="truncate">{s.section.sectionNumber}. {s.section.title}</span>
                {activeId === s.id && <ChevronRight className="w-4 h-4" />}
              </button>
            ))}
        </aside>

        {/* Text Editor */}
        <main className="col-span-9 flex flex-col gap-4 overflow-hidden">
          <Card className={`border-none shadow-none shrink-0 ${isReadOnly ? 'bg-slate-100' : 'bg-blue-50/50'}`}>
            <CardContent className="p-4">
              <h2 className="text-lg font-bold text-blue-900">
                {currentSectionData ? `${currentSectionData.section.sectionNumber}. ${currentSectionData.section.title}` : "Loading..."}
              </h2>
              <p className="text-sm text-blue-700/80 italic mt-1">
                {isReadOnly
                  ? "Bu rapor gönderildiği için şu an sadece görüntüleme modundadır."
                  : "Bu bölümü staj yönergesindeki kriterlere göre doldurunuz."}
              </p>
            </CardContent>
          </Card>

          <div className="flex-1 bg-white border rounded-lg overflow-hidden flex flex-col min-h-0">
            <ReactQuill
              key={activeId}
              theme={isReadOnly ? "bubble" : "snow"}
              readOnly={isReadOnly}
              formats={formats}
              value={reportData[activeId] || ""}
              onChange={(val) => {
                if (!isReadOnly) {
                  setReportData(prev => ({ ...prev, [activeId]: val }));
                }
              }}
              modules={modules}
              className={`flex-1 flex flex-col overflow-hidden ${isReadOnly ? 'opacity-90' : ''}`}
              placeholder={isReadOnly ? "İçerik boş." : `${currentSectionData?.section.question}`}
            />
          </div>
        </main>
      </div>
    </div>
  );
}

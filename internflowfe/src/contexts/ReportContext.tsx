import { createContext, useContext, useState, ReactNode, useCallback } from "react";
import * as ReportApi from "@/api/reportApi";

interface ReportContextType {
  fullReport: ReportApi.ReportResponse | null;
  reportData: Record<number, string>;
  isSaving: boolean;
  isLoading: boolean;
  fetchReport: (internshipId: string, type: any) => Promise<void>;
  saveReportSection: (rsId: number, content: string) => Promise<void>;
  setReportData: React.Dispatch<React.SetStateAction<Record<number, string>>>;
  submitReport: (reportId: string) => Promise<void>;
  saveReportBulk: (updates: Record<string, string>) => Promise<void>;
}

const ReportContext = createContext<ReportContextType | undefined>(undefined);

export function ReportProvider({ children }: { children: ReactNode }) {
  const [fullReport, setFullReport] = useState<ReportApi.ReportResponse | null>(null);
  const [reportData, setReportData] = useState<Record<number, string>>({});
  const [isSaving, setIsSaving] = useState(false);
  const [isLoading, setIsLoading] = useState(false);

  const fetchReport = useCallback(async (internshipId: string, type: ReportApi.ReportType) => {
    setIsLoading(true);
    try {
      const data = await ReportApi.getReport(internshipId, type);
      setFullReport(data);

      const contentMap: Record<number, string> = {};
      data.reportSections.forEach(rs => {
        contentMap[rs.id] = rs.content || "";
      });
      setReportData(contentMap);
    } catch (error) {
      console.error("Fetch hatası:", error);
    } finally {
      setIsLoading(false);
    }
  }, []);

  const updateLocalSection = (rsId: number, content: string) => {
  if (!fullReport) return;

  setFullReport({
    ...fullReport,
    reportSections: fullReport.reportSections.map(rs =>
      rs.id === rsId ? { ...rs, content } : rs
    )
  });
};

const saveReportBulk = async (updates: Record<string, string>) => {
  if (!fullReport) return;

  const previousReport = { ...fullReport };
  setIsSaving(true);

  try {
    setFullReport({
      ...fullReport,
      reportSections: fullReport.reportSections.map(rs => ({
        ...rs,
        content: updates[rs.id] !== undefined ? updates[rs.id] : rs.content
      }))
    });

    const payload: ReportApi.ReportSectionUpdateDTO[] = Object.entries(updates).map(([id, content]) => ({
      id,
      content
    }));
    
    await ReportApi.updateReportSectionsBulk(fullReport.id, payload);

  } catch (error) {
    setFullReport(previousReport);
    console.error("Bulk save failed:", error);
    throw error;
  } finally {
    setIsSaving(false);
  }
};

  const saveReportSection = async (rsId: number, content: string) => {
    setIsSaving(true);
    try {
      await ReportApi.updateReportSection(fullReport.id, rsId, content);

      setReportData(prev => ({ ...prev, [rsId]: content }));

      if (fullReport) {
        setFullReport({
          ...fullReport,
          reportSections: fullReport.reportSections.map(rs =>
            rs.id === rsId ? { ...rs, content } : rs
          )
        });
      }
    } catch (error) {
      console.error("Kaydetme hatası:", error);
    } finally {
      setIsSaving(false);
    }
  };

  const submitReport = async (reportId: string) => {
    setIsSaving(true);
    try {
      await ReportApi.submitFullReport(reportId);
      if (fullReport) {
        setFullReport({ ...fullReport, status: 'SUBMITTED' });
      }
    } catch (error) {
      console.error("Gönderme hatası:", error);
      throw error;
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <ReportContext.Provider value={{ 
      fullReport, reportData, isSaving, isLoading, 
      fetchReport, saveReportSection, setReportData, submitReport,
      saveReportBulk
    }}>
      {children}
    </ReportContext.Provider>
  );
}

export const useReport = () => {
  const context = useContext(ReportContext);
  if (!context) throw new Error("useReport, ReportProvider içinde kullanılmalıdır.");
  return context;
};
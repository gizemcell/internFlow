import axiosClient from "./axiosClient";

export enum ReportType {
  INTERN = "INTERN",
  EVALUATION = "EVALUATION"
}

export interface Section {
  sectionNumber: string;
  id: number;
  title: string;
  question: string;
  questionType: string;
  options: any;
}

export interface ReportSection {
  id: number;
  section: Section;
  content: string;
  score?: number;
}

export interface ReportResponse {
  id: string;
  internshipId: string;
  status: string;
  reportType: ReportType;
  reportSections: ReportSection[];
}

export interface ReportSectionUpdateDTO {
  id: string | number;
  content: string;
}

export const getReport = async (internshipId: string, type: ReportType): Promise<ReportResponse> => {
  const response = await axiosClient.get(`/api/v1/reports/internship/${internshipId}`, {
    params: { type } 
  });
  return response.data;
};

export const getTemplateByReportType = async (type: ReportType): Promise<Section[]> => {
  const response = await axiosClient.get(`/api/v1/reports/sections/template/${type}`);
  return response.data;
};

export const updateReportSection = async (reportId: string, rsId: number, content: string): Promise<void> => {
  await axiosClient.put(`/api/v1/reports/${reportId}/sections/${rsId}`, { content });
};

export const submitFullReport = async (reportId: string): Promise<void> => {
  await axiosClient.post(`/api/v1/reports/${reportId}/submit`);
};

export const requestReportRevision = async (
  reportId: number,
  feedback: string
): Promise<void> => {
  await axiosClient.put(`/api/coordinator/reports/${reportId}/revision`, {
    feedback,
  });
};

export const updateReportSectionsBulk = async (
  reportId: string, 
  updates: ReportSectionUpdateDTO[]
): Promise<void> => {
  await axiosClient.patch(`/api/v1/reports/${reportId}/sections/bulk`, updates);
};

export const approveReportCoordinator = async (reportId: string): Promise<void> => {
  await axiosClient.put(`/api/v1/reports/${reportId}/approve`);
};
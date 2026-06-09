import axiosClient from "./axiosClient";

export interface Internship {
  studentName: string;
  id: number;
  companyName: string;
  startDate: string;
  endDate: string;
  courseCode?: string;
  status: "ONGOING" | "COMPLETED" | "CANCELLED";
}

export interface CoordinatorStudentRecord {
  studentId: string;
  internshipId: string;
  studentName: string;
  studentNumber: number | null;
  companyName: string;
  course: string;
  status: "ONGOING" | "PENDING" | "COMPLETED" | "CANCELLED";
  reportStatus: "DRAFT" | "SUBMITTED" | "COORDINATOR_REVISION_REQUESTED" | "SUPERVISOR_REVISION_REQUESTED" | "APPROVED" | "SUPERVISOR_APPROVED" | null;
  reportSubmittedAt: string | null;
}

export interface CoordinatorStudentPage {
  content: CoordinatorStudentRecord[];
  currentPage: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
}

export interface CoordinatorStudentQuery {
  page: number;
  size: number;
  search?: string;
  courseCodes?: string[];
}


export const getStudentInternships = async (studentId: string): Promise<Internship[]> => {
  const response = await axiosClient.get(`/api/v1/internships/student/${studentId}`);
  return response.data;
};

export interface InternshipStartRequest {
  studentId: string;
  courseCode: string;
  startDate: string;
  endDate: string;
  workingDayCount: number;
  companyName: string;
  supervisorEmail: string;
  supervisorFirstName: string;
  supervisorLastName: string;
  field: string;
}

export const startInternship = async (data: InternshipStartRequest): Promise<Internship> => {
  const response = await axiosClient.post('/api/v1/internships/start', data);
  return response.data;
};

export const getEnrolledCourses = async (studentId: string): Promise<string[]> => {
  const response = await axiosClient.get(`/api/v1/enrollments/student/${studentId}/courses`);
  return response.data;
};

export const getSupervisorInterns = async (supervisorId: string): Promise<Internship[]> => {
  const response = await axiosClient.get(`/api/v1/internships/supervisor/${supervisorId}`);
  return response.data;
};

export const getInternshipDetail = async (id: string): Promise<Internship> => {
  const response = await axiosClient.get(`/api/v1/internships/${id}`);
  return response.data;
};

export const getCoordinatorStudentRecords = async (): Promise<CoordinatorStudentRecord[]> => {
  const response = await axiosClient.get("/api/v1/internships/coordinator/students");
  return response.data;
};

export const getCoordinatorStudentRecordsPaged = async (
  query: CoordinatorStudentQuery,
): Promise<CoordinatorStudentPage> => {
  const params: Record<string, string | string[]> = {
    page: String(query.page),
    size: String(query.size),
  };
  if (query.search) {
    params.search = query.search;
  }
  if (query.courseCodes && query.courseCodes.length > 0) {
    params.courseCodes = query.courseCodes;
  }
  const response = await axiosClient.get("/api/v1/internships/coordinator/students/paged", {
    params,
    paramsSerializer: {
      indexes: null, // sends courseCodes=A&courseCodes=B instead of courseCodes[0]=A
    },
  });
  return response.data;
};

export const updateInternshipStatus = async (internshipId: string, status: "COMPLETED" | "CANCELLED" | "ONGOING" | "PENDING") => {
  const response = await axiosClient.patch(`/api/v1/internships/${internshipId}/status`, null, {
    params: { status }
  });
  return response.data;
};
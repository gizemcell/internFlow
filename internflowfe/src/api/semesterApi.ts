import axiosClient from "./axiosClient";

// Backend'deki güncel SemesterResponseDTO'nun birebir karşılığı
export interface SemesterDTO {
  id?: string;
  academicYearFrom: number;
  academicYearTo: number;
  term: "FALL" | "SPRING" | "SUMMER";
  startDate: string; // ISO format: "YYYY-MM-DD"
  endDate: string;   // ISO format: "YYYY-MM-DD"
  active: boolean;
}

const API_BASE_URL = "http://localhost:8080/api/v1";


export const semesterApi = {

  // 1. Tüm dönemleri getir
  getAllSemesters: async (): Promise<SemesterDTO[]> => {
    const response = await axiosClient.get<SemesterDTO[]>("/api/v1/semesters");
    return response.data;
  },

  // 2. Yeni dönem oluştur
  createSemester: async (semester: SemesterDTO, authorId: string): Promise<SemesterDTO> => {
    const response = await axiosClient.post<SemesterDTO>("/api/v1/semesters", semester, {
      params: { authorId }, // ?authorId=... şeklinde ekler
    });
    return response.data;
  },

  // 3. Mevcut dönemi güncelle
  updateSemester: async (id: string, semester: SemesterDTO): Promise<SemesterDTO> => {
    const response = await axiosClient.put<SemesterDTO>(`/api/v1/semesters/${id}`, semester);
    return response.data;
  },

  deleteSemester: async (id: string): Promise<void> => {
    await axiosClient.delete(`/api/v1/semesters/${id}`);
  },

  // 4. Dönem durumunu (Active/Archived) değiştir
  toggleStatus: async (id: string): Promise<SemesterDTO> => {
    const response = await axiosClient.patch<SemesterDTO>(`/api/v1/semesters/${id}/toggle-status`);
    return response.data;
  },

  // 5. Öğrenci CSV dosyası yükleme
  uploadStudents: async (file: File, courseCode: string, semesterId: string): Promise<string> => {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("courseCode", courseCode);
    formData.append("semesterId", semesterId);

    const response = await axiosClient.post("/api/v1/enrollments/upload", formData, {
      headers: {
        "Content-Type": "multipart/form-data"
      },
    });
    return response.data;
  }
};
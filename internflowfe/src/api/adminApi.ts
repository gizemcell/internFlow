import axiosClient from "./axiosClient";

export interface AdminDashboardStats {
  totalUsers: number;
  activeSemesters: number;
  faqEntries: number;
  auditActions: number;
}

export interface AdminUserStats {
  students: number;
  coordinators: number;
  supervisors: number;
  admins: number;
}

export interface SystemUserDTO {
  id: string;
  name: string;
  email: string;
  role: string;
  studentNumber?: string;
  companyName?: string;
  advisorName?: string;
}

export const adminApi = {
  getDashboardStats: async (): Promise<AdminDashboardStats> => {
    const { data } = await axiosClient.get<AdminDashboardStats>(
      "/api/v1/admin/dashboard/stats"
    );
    return data;
  },

  getUserStats: async (): Promise<AdminUserStats> => {
    const { data } = await axiosClient.get<AdminUserStats>(
      "/api/v1/admin/users/stats"
    );
    return data;
  },

  getUsersByRole: async (role: string): Promise<SystemUserDTO[]> => {
    const { data } = await axiosClient.get<SystemUserDTO[]>(
      `/api/v1/admin/users?role=${role}`
    );
    return data;
  },

  updateUser: async (id: string, payload: Record<string, string>): Promise<SystemUserDTO> => {
    const { data } = await axiosClient.put<SystemUserDTO>(
      `/api/v1/admin/users/${id}`,
      payload
    );
    return data;
  },

  deleteUser: async (id: string, currentUserId?: string): Promise<void> => {
    const headers: Record<string, string> = {};
    if (currentUserId) {
      headers["X-Current-User-Id"] = currentUserId;
    }
    await axiosClient.delete(`/api/v1/admin/users/${id}`, { headers });
  },

  createUser: async (payload: Record<string, string>): Promise<SystemUserDTO> => {
    const { data } = await axiosClient.post<SystemUserDTO>("/api/v1/admin/users", payload);
    return data;
  },
};


import axiosClient from "./axiosClient";

export type NotificationCategory = "INFO" | "SUCCESS" | "WARNING" | "ERROR";
export type NotificationTargetType =
  | "INDIVIDUAL"
  | "ALL_STUDENTS"
  | "ALL_COORDINATORS"
  | "GLOBAL";

export interface NotificationItem {
  id: number;
  title: string;
  content: string;
  actionUrl?: string | null;
  category: NotificationCategory;
  targetType: NotificationTargetType;
  createdAt: string;
  read: boolean;
}

export interface UnreadCountResponse {
  unreadCount: number;
}

export interface MarkAllReadResponse {
  markedCount: number;
}

export const notificationApi = {
  getNotifications: async (): Promise<NotificationItem[]> => {
    const { data } = await axiosClient.get<NotificationItem[]>("/api/v1/notifications");
    return data ?? [];
  },

  getUnreadCount: async (): Promise<number> => {
    const { data } = await axiosClient.get<UnreadCountResponse>(
      "/api/v1/notifications/unread-count"
    );
    return data?.unreadCount ?? 0;
  },

  markAsRead: async (id: number): Promise<void> => {
    await axiosClient.patch(`/api/v1/notifications/${id}/read`);
  },

  markAllAsRead: async (): Promise<number> => {
    const { data } = await axiosClient.patch<MarkAllReadResponse>(
      "/api/v1/notifications/read-all"
    );
    return data?.markedCount ?? 0;
  },
};

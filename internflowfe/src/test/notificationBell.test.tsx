import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor, fireEvent } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { NotificationBell } from "@/components/NotificationBell";
import { notificationApi } from "@/api/notificationApi";

vi.mock("@/api/notificationApi", () => ({
  notificationApi: {
    getNotifications: vi.fn(),
    getUnreadCount: vi.fn(),
    markAsRead: vi.fn(),
    markAllAsRead: vi.fn(),
  },
}));

describe("NotificationBell", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("renders empty state when there are no notifications", async () => {
    vi.mocked(notificationApi.getNotifications).mockResolvedValue([]);
    vi.mocked(notificationApi.getUnreadCount).mockResolvedValue(0);

    render(
      <MemoryRouter>
        <NotificationBell />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByLabelText("Notifications")).toBeInTheDocument();
    });
  });

  it("shows unread count badge", async () => {
    vi.mocked(notificationApi.getNotifications).mockResolvedValue([
      {
        id: 1,
        title: "Test",
        content: "Body",
        category: "INFO",
        targetType: "INDIVIDUAL",
        createdAt: new Date().toISOString(),
        read: false,
      },
    ]);
    vi.mocked(notificationApi.getUnreadCount).mockResolvedValue(2);

    render(
      <MemoryRouter>
        <NotificationBell />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText("2")).toBeInTheDocument();
    });
  });

  it("marks a notification as read when clicked", async () => {
    vi.mocked(notificationApi.getNotifications).mockResolvedValue([
      {
        id: 5,
        title: "Revision requested",
        content: "Please update your report.",
        category: "WARNING",
        targetType: "INDIVIDUAL",
        createdAt: new Date().toISOString(),
        read: false,
      },
    ]);
    vi.mocked(notificationApi.getUnreadCount).mockResolvedValue(1);
    vi.mocked(notificationApi.markAsRead).mockResolvedValue();

    render(
      <MemoryRouter>
        <NotificationBell />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByLabelText("Notifications"));
    await waitFor(() => {
      expect(screen.getByText("Revision requested")).toBeInTheDocument();
    });
    fireEvent.click(screen.getByText("Revision requested"));

    await waitFor(() => {
      expect(notificationApi.markAsRead).toHaveBeenCalledWith(5);
    });
  });
});

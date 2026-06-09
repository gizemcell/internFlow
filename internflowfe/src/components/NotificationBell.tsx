import { useCallback, useEffect, useState } from "react";
import { Bell } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { Badge } from "@/components/ui/badge";
import {
  notificationApi,
  NotificationItem,
} from "@/api/notificationApi";
import { formatDistanceToNow } from "date-fns";

function formatNotificationTime(createdAt?: string): string {
  if (!createdAt) {
    return "Recently";
  }
  try {
    return formatDistanceToNow(new Date(createdAt), { addSuffix: true });
  } catch {
    return "Recently";
  }
}

function categoryBorderClass(category?: NotificationItem["category"]): string {
  switch (category) {
    case "ERROR":
      return "border-destructive/30";
    case "WARNING":
      return "border-amber-500/30";
    case "SUCCESS":
      return "border-emerald-500/30";
    default:
      return "border-primary/20";
  }
}

export function NotificationBell() {
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [items, count] = await Promise.all([
        notificationApi.getNotifications(),
        notificationApi.getUnreadCount(),
      ]);
      setNotifications(items);
      setUnreadCount(count);
    } catch {
      setError("Could not load notifications. Please try again.");
      setNotifications([]);
      setUnreadCount(0);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refresh();
    const interval = setInterval(refresh, 60_000);
    return () => clearInterval(interval);
  }, [refresh]);

  useEffect(() => {
    if (open) {
      refresh();
    }
  }, [open, refresh]);

  const handleMarkAsRead = async (notification: NotificationItem) => {
    if (notification.read) {
      if (notification.actionUrl) {
        navigate(notification.actionUrl);
        setOpen(false);
      }
      return;
    }

    try {
      await notificationApi.markAsRead(notification.id);
      setNotifications((prev) =>
        prev.map((n) => (n.id === notification.id ? { ...n, read: true } : n))
      );
      setUnreadCount((prev) => Math.max(0, prev - 1));
    } catch {
      setError("Could not mark notification as read.");
    }

    if (notification.actionUrl) {
      navigate(notification.actionUrl);
      setOpen(false);
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      await notificationApi.markAllAsRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
    } catch {
      setError("Could not mark all notifications as read.");
    }
  };

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button variant="ghost" size="icon" className="relative" aria-label="Notifications">
          <Bell className="h-4 w-4" />
          {unreadCount > 0 && (
            <Badge className="absolute -top-1 -right-1 h-4 min-w-4 px-1 flex items-center justify-center text-[10px] bg-destructive text-destructive-foreground">
              {unreadCount > 99 ? "99+" : unreadCount}
            </Badge>
          )}
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-80 p-0" align="end">
        <div className="p-3 border-b flex items-center justify-between gap-2">
          <h4 className="font-semibold text-sm">Notifications</h4>
          {unreadCount > 0 && (
            <Button
              variant="ghost"
              size="sm"
              className="h-7 text-xs"
              onClick={handleMarkAllAsRead}
            >
              Mark all read
            </Button>
          )}
        </div>
        <div className="max-h-80 overflow-y-auto p-2">
          {loading && notifications.length === 0 && (
            <p className="text-sm text-muted-foreground p-2">Loading notifications…</p>
          )}
          {error && (
            <p className="text-sm text-destructive p-2">{error}</p>
          )}
          {!loading && !error && notifications.length === 0 && (
            <p className="text-sm text-muted-foreground p-2">No notifications yet.</p>
          )}
          <div className="space-y-2">
            {notifications.map((notification) => (
              <button
                key={notification.id}
                type="button"
                onClick={() => handleMarkAsRead(notification)}
                className={`w-full text-left p-2 rounded text-sm transition-colors hover:bg-muted/80 ${
                  !notification.read ? "bg-primary/5 border" : "bg-muted border border-transparent"
                } ${categoryBorderClass(notification.category)}`}
              >
                <p className="font-medium text-foreground">
                  {notification.title || "Notification"}
                </p>
                <p className="text-muted-foreground mt-0.5">
                  {notification.content || "No details available."}
                </p>
                <p className="text-xs text-muted-foreground mt-1">
                  {formatNotificationTime(notification.createdAt)}
                </p>
              </button>
            ))}
          </div>
        </div>
      </PopoverContent>
    </Popover>
  );
}

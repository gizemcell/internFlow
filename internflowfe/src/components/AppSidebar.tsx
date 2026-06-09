import { useLocation } from "react-router-dom";
import {
  Sidebar, SidebarContent, SidebarGroup, SidebarGroupContent,
  SidebarGroupLabel, SidebarMenu, SidebarMenuButton, SidebarMenuItem,
  useSidebar,
} from "@/components/ui/sidebar";
import { NavLink } from "@/components/NavLink";
import { useAuth, UserRole } from "@/contexts/AuthContext";
import {
  Users, Settings, HelpCircle, GraduationCap, FileText, Calendar,
  BarChart3, ClipboardCheck, MessageSquare, BookOpen, Bell, Home,
} from "lucide-react";

interface NavItem {
  title: string;
  url: string;
  icon: React.ElementType;
}

const navByRole: Record<UserRole, { label: string; items: NavItem[] }[]> = {
  admin: [
    {
      label: "Management",
      items: [
        { title: "Dashboard", url: "/admin", icon: Home },
        { title: "Users", url: "/admin/users", icon: Users },
        { title: "Semesters", url: "/admin/semesters", icon: Calendar },
        { title: "Rule Engine", url: "/admin/rules", icon: Settings },
      ],
    },
    {
      label: "Content",
      items: [
        { title: "Content Management", url: "/admin/content", icon: FileText },
        { title: "FAQ Management", url: "/admin/content/faq", icon: HelpCircle },
      ],
    },
  ],
  student: [
    {
      label: "Internship",
      items: [
        { title: "My Internships", url: "/student", icon: GraduationCap },
        //{ title: "Feedback Surveys", url: "/student/surveys", icon: ClipboardCheck },
      ],
    },
    {
      label: "Support",
      items: [
        { title: "FAQ", url: "/student/faq", icon: HelpCircle },
      ],
    },
  ],
  coordinator: [
    {
      label: "Management",
      items: [
        { title: "Semesters", url: "/coordinator", icon: Calendar },
        { title: "Student List", url: "/coordinator/students", icon: Users },
        { title: "Statistics", url: "/coordinator/statistics", icon: BarChart3 },
        { title: "FAQ", url: "/coordinator/faq", icon: HelpCircle },
      ],
    },
  ],
  supervisor: [
    {
      label: "Interns",
      items: [
        { title: "My Interns", url: "/supervisor", icon: FileText },
      ],
    },
  ],
};

export function AppSidebar() {
  const { state } = useSidebar();
  const collapsed = state === "collapsed";
  const { role } = useAuth();
  const location = useLocation();

  if (!role) return null;

  const groups = navByRole[role] || [];

  return (
    <Sidebar collapsible="icon">
      <SidebarContent>
        <div className="flex items-center gap-2 px-4 py-5">
          <GraduationCap className="h-6 w-6 text-sidebar-primary" />
          {!collapsed && (
            <span className="text-lg font-bold text-sidebar-foreground">InternFlow</span>
          )}
        </div>
        {groups.map((group) => (
          <SidebarGroup key={group.label}>
            <SidebarGroupLabel>{group.label}</SidebarGroupLabel>
            <SidebarGroupContent>
              <SidebarMenu>
                {group.items.map((item) => (
                  <SidebarMenuItem key={item.url}>
                    <SidebarMenuButton asChild>
                      <NavLink
                        to={item.url}
                        end={item.url === "/admin" || item.url === "/student" || item.url === "/coordinator" || item.url === "/admin/content"}
                        className="hover:bg-sidebar-accent/50"
                        activeClassName="bg-sidebar-accent text-sidebar-primary font-medium"
                      >
                        <item.icon className="mr-2 h-4 w-4" />
                        {!collapsed && <span>{item.title}</span>}
                      </NavLink>
                    </SidebarMenuButton>
                  </SidebarMenuItem>
                ))}
              </SidebarMenu>
            </SidebarGroupContent>
          </SidebarGroup>
        ))}
      </SidebarContent>
    </Sidebar>
  );
}

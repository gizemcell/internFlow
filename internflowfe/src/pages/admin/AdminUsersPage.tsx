import { useState, useEffect } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { MoreHorizontal, Plus, Search, Users, AlertCircle } from "lucide-react";
import { adminApi, AdminUserStats, SystemUserDTO } from "@/api/adminApi";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { useToast } from "@/hooks/use-toast";
import { useAuth } from "@/contexts/AuthContext";

export default function AdminUsersPage() {
  const [search, setSearch] = useState("");
  const [createOpen, setCreateOpen] = useState(false);
  const [editUser, setEditUser] = useState<SystemUserDTO | null>(null);

  // --- User stats (top cards only) ---
  const [stats, setStats] = useState<AdminUserStats | null>(null);
  const [statsLoading, setStatsLoading] = useState(true);
  const [statsError, setStatsError] = useState(false);

  useEffect(() => {
    setStatsLoading(true);
    setStatsError(false);
    adminApi
      .getUserStats()
      .then((data) => setStats(data))
      .catch(() => setStatsError(true))
      .finally(() => setStatsLoading(false));
  }, []);

  const [activeTab, setActiveTab] = useState("students");
  const [users, setUsers] = useState<SystemUserDTO[]>([]);
  const [usersLoading, setUsersLoading] = useState(false);
  const [usersError, setUsersError] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [isDeleting, setIsDeleting] = useState<string | null>(null);
  const { toast } = useToast();
  const { userId } = useAuth();

  useEffect(() => {
    let role = "STUDENT";
    if (activeTab === "coordinators") role = "COORDINATOR";
    else if (activeTab === "supervisors") role = "SUPERVISOR";
    else if (activeTab === "admins") role = "ADMIN";

    setUsersLoading(true);
    setUsersError(false);
    adminApi.getUsersByRole(role)
      .then(data => setUsers(data))
      .catch(() => setUsersError(true))
      .finally(() => setUsersLoading(false));
  }, [activeTab, refreshKey]);

  const [createRole, setCreateRole] = useState("");
  const [isCreating, setIsCreating] = useState(false);

  const onCreateUser = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (isCreating) return;

    const fd = new FormData(e.currentTarget);
    const data = Object.fromEntries(fd) as Record<string, string>;
    data.role = createRole;

    if (!data.firstName?.trim() || !data.lastName?.trim()) {
      alert("First Name and Last Name are required");
      return;
    }
    if (!data.email?.trim() || !/^\S+@\S+\.\S+$/.test(data.email)) {
      alert("Please enter a valid email address");
      return;
    }
    if (!data.password?.trim()) {
      alert("Password is required");
      return;
    }
    if (createRole === "STUDENT" && !data.studentNumber?.trim()) {
      alert("Student Number is required");
      return;
    }
    if (createRole === "SUPERVISOR" && !data.companyName?.trim()) {
      alert("Company Name is required");
      return;
    }

    setIsCreating(true);
    try {
      await adminApi.createUser(data);
      toast({
        title: "Success",
        description: "User created successfully.",
      });
      setCreateOpen(false);
      setCreateRole("");
      setRefreshKey((k) => k + 1);
      adminApi.getUserStats().then((data) => setStats(data)).catch(() => {});
    } catch (err: any) {
      if (err?.response?.status === 409) {
        alert(err?.response?.data?.message || "User already exists (email or student number conflict).");
      } else {
        alert(err?.response?.data?.message || "Failed to create user. Please try again.");
      }
    } finally {
      setIsCreating(false);
    }
  };

  const onUpdateUser = async (id: string, data: Record<string, string>) => {
    if (!data.name?.trim()) {
      alert("Name cannot be empty");
      return;
    }
    if (!data.email?.trim() || !/^\S+@\S+\.\S+$/.test(data.email)) {
      alert("Please enter a valid email address");
      return;
    }

    if (!window.confirm("Are you sure you want to save these changes?")) {
      return;
    }

    try {
      await adminApi.updateUser(id, data);
      toast({
        title: "Success",
        description: "User updated successfully.",
      });
      setEditUser(null);
      setRefreshKey((k) => k + 1);
      adminApi.getUserStats().then((data) => setStats(data)).catch(() => {});
    } catch (err: any) {
      alert(err?.response?.data?.message || "Failed to update user. Please try again.");
    }
  };

  const onDeleteUser = async (user: SystemUserDTO) => {
    if (isDeleting) return;

    if (!window.confirm(`Are you sure you want to delete ${user.name} (${user.email})?`)) {
      return;
    }

    setIsDeleting(user.id);
    try {
      await adminApi.deleteUser(user.id, userId || undefined);
      toast({
        title: "Success",
        description: "User deleted successfully.",
      });
      setRefreshKey((k) => k + 1);
      adminApi.getUserStats().then((data) => setStats(data)).catch(() => {});
    } catch (err: any) {
      if (err?.response?.status === 403) {
        alert("You cannot delete your own admin account.");
      } else if (err?.response?.status === 409) {
        alert("Cannot delete user because they have associated records.");
      } else {
        alert(err?.response?.data?.message || "Failed to delete user.");
      }
    } finally {
      setIsDeleting(null);
    }
  };

  const matchesSearch = (user: SystemUserDTO, tab: string, search: string) => {
    const trimmedSearch = search.trim();
    if (!trimmedSearch) return true;
    const s = trimmedSearch.toLowerCase();
    const check = (val?: string | null) => val?.toLowerCase().includes(s);

    if (check(user.name) || check(user.email)) return true;

    if (tab === "students" && (check(user.studentNumber) || check(user.advisorName))) return true;
    if (tab === "supervisors" && check(user.companyName)) return true;

    return false;
  };

  const HighlightText = ({ text, search }: { text?: string | null, search: string }) => {
    if (!text) return null;
    const trimmedSearch = search.trim();
    if (!trimmedSearch) return <>{text}</>;

    const escapedSearch = trimmedSearch.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const parts = text.split(new RegExp(`(${escapedSearch})`, 'gi'));
    return (
      <>
        {parts.map((part, i) =>
          part.toLowerCase() === trimmedSearch.toLowerCase() ? (
            <mark key={i} className="rounded bg-yellow-200 px-0.5 text-black">
              {part}
            </mark>
          ) : (
            <span key={i}>{part}</span>
          )
        )}
      </>
    );
  };

  const UserTable = ({ tab }: { tab: string }) => {
    const filtered = users.filter((u) => matchesSearch(u, tab, search));
    return (
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Name</TableHead>
            <TableHead>Email</TableHead>
            {tab === "students" && <TableHead>Student No.</TableHead>}
            {tab === "students" && <TableHead>Advisor Name</TableHead>}
            {tab === "supervisors" && <TableHead>Company</TableHead>}
            <TableHead className="w-12"></TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {usersLoading && (
            <TableRow><TableCell colSpan={6} className="text-center text-muted-foreground py-8">Loading users...</TableCell></TableRow>
          )}
          {usersError && !usersLoading && (
            <TableRow><TableCell colSpan={6} className="text-center text-destructive py-8">Failed to load users</TableCell></TableRow>
          )}
          {!usersLoading && !usersError && filtered.map((user) => (
            <TableRow key={user.id}>
              <TableCell className="font-medium"><HighlightText text={user.name} search={search} /></TableCell>
              <TableCell><HighlightText text={user.email} search={search} /></TableCell>
              {tab === "students" && <TableCell>{user.studentNumber ? <HighlightText text={user.studentNumber} search={search} /> : "—"}</TableCell>}
              {tab === "students" && <TableCell>{user.advisorName ? <HighlightText text={user.advisorName} search={search} /> : "—"}</TableCell>}
              {tab === "supervisors" && <TableCell>{user.companyName ? <HighlightText text={user.companyName} search={search} /> : "—"}</TableCell>}
              <TableCell>
                <DropdownMenu>
                  <DropdownMenuTrigger asChild>
                    <Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button>
                  </DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    <DropdownMenuItem onClick={() => setEditUser(user)}>Edit</DropdownMenuItem>
                    <DropdownMenuItem className="text-destructive" disabled={isDeleting === user.id || userId === user.id} onClick={() => onDeleteUser(user)}>
                      {isDeleting === user.id ? "Deleting..." : "Delete"}
                    </DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>
              </TableCell>
            </TableRow>
          ))}
          {!usersLoading && !usersError && filtered.length === 0 && (
            <TableRow><TableCell colSpan={6} className="text-center text-muted-foreground py-8">No users found</TableCell></TableRow>
          )}
        </TableBody>
      </Table>
    );
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Manage System Users</h1>
          <p className="text-muted-foreground">Create, update, activate, and manage user records.</p>
        </div>
        <Button onClick={() => setCreateOpen(true)}><Plus className="mr-2 h-4 w-4" />Create User</Button>
      </div>

      <div className="flex items-center gap-4">
        <div className="relative flex-1 max-w-sm">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input placeholder="Search users..." className="pl-9" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
      </div>

      {statsError && (
        <div className="flex items-center gap-2 rounded-md border border-destructive/40 bg-destructive/10 px-4 py-2 text-sm text-destructive">
          <AlertCircle className="h-4 w-4 shrink-0" />
          <span>Could not load user counts. The table data below is unaffected.</span>
        </div>
      )}

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
        <Card>
          <CardContent className="pt-6 flex items-center gap-3">
            <Users className="h-8 w-8 text-primary" />
            <div>
              <p className="text-2xl font-bold">
                {statsLoading ? "—" : statsError ? "—" : stats?.students ?? 0}
              </p>
              <p className="text-sm text-muted-foreground">Students</p>
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-6 flex items-center gap-3">
            <Users className="h-8 w-8 text-info" />
            <div>
              <p className="text-2xl font-bold">
                {statsLoading ? "—" : statsError ? "—" : stats?.coordinators ?? 0}
              </p>
              <p className="text-sm text-muted-foreground">Coordinators</p>
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-6 flex items-center gap-3">
            <Users className="h-8 w-8 text-warning" />
            <div>
              <p className="text-2xl font-bold">
                {statsLoading ? "—" : statsError ? "—" : stats?.supervisors ?? 0}
              </p>
              <p className="text-sm text-muted-foreground">Supervisors</p>
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-6 flex items-center gap-3">
            <Users className="h-8 w-8 text-destructive" />
            <div>
              <p className="text-2xl font-bold">
                {statsLoading ? "—" : statsError ? "—" : stats?.admins ?? 0}
              </p>
              <p className="text-sm text-muted-foreground">Admins</p>
            </div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <Tabs value={activeTab} onValueChange={setActiveTab}>
          <CardHeader>
            <TabsList>
              <TabsTrigger value="students">Students</TabsTrigger>
              <TabsTrigger value="coordinators">Coordinators</TabsTrigger>
              <TabsTrigger value="supervisors">Supervisors</TabsTrigger>
              <TabsTrigger value="admins">Admins</TabsTrigger>
            </TabsList>
          </CardHeader>
          <CardContent>
            <TabsContent value="students"><UserTable tab="students" /></TabsContent>
            <TabsContent value="coordinators"><UserTable tab="coordinators" /></TabsContent>
            <TabsContent value="supervisors"><UserTable tab="supervisors" /></TabsContent>
            <TabsContent value="admins"><UserTable tab="admins" /></TabsContent>
          </CardContent>
        </Tabs>
      </Card>

      {/* Create User Dialog */}
      <Dialog open={createOpen} onOpenChange={(val) => {
        setCreateOpen(val);
        if (!val) setCreateRole("");
      }}>
        <DialogContent>
          <DialogHeader><DialogTitle>Create New User</DialogTitle></DialogHeader>
          <form onSubmit={onCreateUser} className="space-y-4">
            <div className="space-y-2">
              <Label>Role</Label>
              <Select value={createRole} onValueChange={setCreateRole}>
                <SelectTrigger><SelectValue placeholder="Select role" /></SelectTrigger>
                <SelectContent>
                  <SelectItem value="STUDENT">Student</SelectItem>
                  <SelectItem value="COORDINATOR">Coordinator</SelectItem>
                  <SelectItem value="SUPERVISOR">Supervisor</SelectItem>
                  <SelectItem value="ADMIN">Admin</SelectItem>
                </SelectContent>
              </Select>
            </div>
            
            {createRole && (
              <>
                <div className="space-y-2"><Label>First Name</Label><Input name="firstName" required /></div>
                <div className="space-y-2"><Label>Last Name</Label><Input name="lastName" required /></div>
                <div className="space-y-2"><Label>Email</Label><Input name="email" type="email" required /></div>
                <div className="space-y-2"><Label>Password</Label><Input name="password" type="password" required /></div>
                
                {createRole === "STUDENT" && (
                  <div className="space-y-2"><Label>Student Number</Label><Input name="studentNumber" required /></div>
                )}
                {createRole === "STUDENT" && (
                  <div className="space-y-2"><Label>Advisor Name</Label><Input name="advisorName" /></div>
                )}
                {createRole === "SUPERVISOR" && (
                  <div className="space-y-2"><Label>Company Name</Label><Input name="companyName" required /></div>
                )}
              </>
            )}

            <div className="flex justify-end gap-2">
              <Button variant="outline" type="button" onClick={() => { setCreateOpen(false); setCreateRole(""); }} disabled={isCreating}>Cancel</Button>
              <Button type="submit" disabled={!createRole || isCreating}>{isCreating ? "Creating..." : "Create"}</Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      {/* Edit User Dialog */}
      <Dialog open={!!editUser} onOpenChange={() => setEditUser(null)}>
        <DialogContent>
          <DialogHeader><DialogTitle>Edit User</DialogTitle></DialogHeader>
          {editUser && (
            <form onSubmit={(e) => { e.preventDefault(); const fd = new FormData(e.currentTarget); onUpdateUser(editUser.id, Object.fromEntries(fd) as Record<string, string>); }} className="space-y-4">
              <div className="space-y-2"><Label>Full Name</Label><Input name="name" defaultValue={editUser.name} required /></div>
              <div className="space-y-2"><Label>Email</Label><Input name="email" type="email" defaultValue={editUser.email} required /></div>
              {(editUser.role === "STUDENT") && (
                <div className="space-y-2"><Label>Student Number</Label><Input name="studentNumber" defaultValue={editUser.studentNumber} /></div>
              )}
              {(editUser.role === "STUDENT") && (
                <div className="space-y-2"><Label>Advisor Name</Label><Input name="advisorName" defaultValue={editUser.advisorName} /></div>
              )}
              {(editUser.role === "SUPERVISOR") && (
                <div className="space-y-2"><Label>Company</Label><Input name="companyName" defaultValue={editUser.companyName} /></div>
              )}
              <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setEditUser(null)}>Cancel</Button><Button type="submit">Save Changes</Button></div>
            </form>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

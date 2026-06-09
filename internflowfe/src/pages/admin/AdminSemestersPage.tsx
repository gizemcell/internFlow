import { useState, useEffect } from "react";
import { semesterApi, SemesterDTO } from "@/api/semesterApi";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Switch } from "@/components/ui/switch";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { MoreHorizontal, Plus } from "lucide-react";
import { toast } from "sonner"; // For user feedback
import { useAuth } from "@/contexts/AuthContext";

export default function AdminSemestersPage() {
  const [semesters, setSemesters] = useState<SemesterDTO[]>([]);
  const [configOpen, setConfigOpen] = useState(false);
  const [selectedSemester, setSelectedSemester] = useState<SemesterDTO | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [dateError, setDateError] = useState("");
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    loadSemesters();
  }, []);

  const loadSemesters = async () => {
    try {
      setIsLoading(true);
      const data = await semesterApi.getAllSemesters();
      setSemesters(data);
    } catch (error) {
      console.error("Dönemler yüklenemedi:", error);
      toast.error("Failed to load semesters from the backend.");
    } finally {
      setIsLoading(false);
    }
  };

  const onToggleStatus = async (id: string | undefined) => {
    if (!id) return;
    try {
      await semesterApi.toggleStatus(id);
      loadSemesters();
      toast.success("Semester status updated.");
    } catch (error) {
      console.error("Durum güncellenemedi:", error);
      toast.error("Failed to update status.");
    }
  };

  const onSaveConfig = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedSemester || !selectedSemester.id) return;

    const fd = new FormData(e.currentTarget as HTMLFormElement);
    const start = fd.get("startDate") as string;
    const end = fd.get("endDate") as string;

    if (end < start) { 
      setDateError("End Date cannot be earlier than Start Date."); 
      return; 
    }
    setDateError("");

    try {
      // 1. Update Dates
      await semesterApi.updateSemester(selectedSemester.id, {
        ...selectedSemester,
        startDate: start,
        endDate: end,
      });

      // 2. Upload file if exists
      const file = fd.get("studentFile") as File;
      const courseCode = fd.get("courseCode") as string;

      if (file && file.size > 0 && courseCode && selectedSemester.id) {
        await semesterApi.uploadStudents(file, courseCode, selectedSemester.id);
        console.log("Öğrenciler başarıyla yüklendi!");
        toast.success("Students uploaded successfully.");
      }

      toast.success("Semester updated successfully.");
      loadSemesters();
      setConfigOpen(false);

    } catch (error) {
      console.error("Konfigürasyon kaydedilemedi:", error);
      setDateError("Kaydetme işlemi başarısız oldu.");
      toast.error("Failed to update semester configuration.");
    }
  };

  const onDeleteSemester = async (id: string) => {
    if (!window.confirm("Are you sure? This will also delete all student enrollments for this semester.")) return;
    
    try {
      await semesterApi.deleteSemester(id);
      loadSemesters();
      toast.success("Semester deleted successfully.");
    } catch (error) {
      console.error("Dönem silinemedi:", error);
      alert("Dönem silinirken bir hata oluştu. Üzerinde aktif stajlar olabilir.");
    }
  };

  const { userId } = useAuth();
  const onCreateSemester = async (e: React.FormEvent) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget as HTMLFormElement);
    
    const newSemester: SemesterDTO = {
      academicYearFrom: parseInt(fd.get("academicYearFrom") as string),
      academicYearTo: parseInt(fd.get("academicYearTo") as string),
      term: fd.get("term") as "FALL" | "SPRING" | "SUMMER",
      startDate: fd.get("startDate") as string,
      endDate: fd.get("endDate") as string,
      active: true,
    };

    try {
      await semesterApi.createSemester(newSemester, userId || "");
      setCreateOpen(false);
      loadSemesters();
      toast.success("Semester created successfully.");
    } catch (error) {
      console.error("Dönem oluşturulamadı:", error);
      toast.error("Failed to create semester.");
    }
  };

  if (isLoading) return <div className="p-8 text-center text-muted-foreground">Loading semesters...</div>;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Semesters & Rule Engine</h1>
          <p className="text-muted-foreground">Configure academic periods, dates, and student lists.</p>
        </div>
        <Button onClick={() => setCreateOpen(true)}><Plus className="mr-2 h-4 w-4" />New Semester</Button>
      </div>

      <Card>
        <CardContent className="pt-6">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Semester</TableHead>
                <TableHead>Dates</TableHead>
                <TableHead>Status</TableHead>
                <TableHead className="w-12"></TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {semesters.map((sem) => (
                <TableRow key={sem.id}>
                  <TableCell className="font-medium">
                    {sem.term} {sem.academicYearFrom}-{sem.academicYearTo}
                  </TableCell>
                  <TableCell>{sem.startDate} / {sem.endDate}</TableCell>
                  <TableCell>
                    <div className="flex items-center gap-2">
                      <Switch 
                        checked={sem.active} 
                        onCheckedChange={() => onToggleStatus(sem.id)} 
                      />
                      <Badge variant={sem.active ? "default" : "secondary"} className={sem.active ? "bg-success text-success-foreground" : ""}>
                        {sem.active ? "Active" : "Archived"}
                      </Badge>
                    </div>
                  </TableCell>
                  <TableCell>
                    <DropdownMenu>
                      <DropdownMenuTrigger asChild><Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button></DropdownMenuTrigger>
                      <DropdownMenuContent align="end">
                        <DropdownMenuItem onClick={() => { setSelectedSemester(sem); setConfigOpen(true); setDateError(""); }}>Configure</DropdownMenuItem>
                        <DropdownMenuItem 
                          className="text-destructive focus:text-destructive" 
                          onClick={() => { if (sem.id) onDeleteSemester(sem.id); }}
                        >
                          Delete Semester
                        </DropdownMenuItem>
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </TableCell>
                </TableRow>
              ))}
              {semesters.length === 0 && (
                <TableRow>
                  <TableCell colSpan={4} className="text-center text-muted-foreground py-8">
                    No semesters found. Create one to get started.
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      {/* Config Dialog */}
      <Dialog open={configOpen} onOpenChange={setConfigOpen}>
        <DialogContent className="max-w-lg">
          <DialogHeader>
             <DialogTitle>Configure: {selectedSemester?.term} {selectedSemester?.academicYearFrom}-{selectedSemester?.academicYearTo}</DialogTitle>
          </DialogHeader>
          {selectedSemester && (
            <form key={selectedSemester.id} onSubmit={onSaveConfig} className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-2">
                    <Label>Start Date</Label>
                    <Input name="startDate" type="date" defaultValue={selectedSemester.startDate} />
                </div>
                <div className="space-y-2">
                    <Label>End Date</Label>
                    <Input name="endDate" type="date" defaultValue={selectedSemester.endDate} />
                </div>
              </div>
              {dateError && <p className="text-sm text-destructive">{dateError}</p>}
              
              <div className="space-y-2">
                  <Label>Upload Student List</Label>
                  <Select name="courseCode">
                    <SelectTrigger><SelectValue placeholder="Select course" /></SelectTrigger>
                    <SelectContent>
                      <SelectItem value="bbm325">BBM325</SelectItem>
                      <SelectItem value="bbm425">BBM425</SelectItem>
                      <SelectItem value="ain325">AIN325</SelectItem>
                      <SelectItem value="ain425">AIN425</SelectItem>
                    </SelectContent>
                  </Select>
                  <Input type="file" name="studentFile" accept=".csv" />
              </div>
              <div className="flex justify-end gap-2">
                <Button variant="outline" type="button" onClick={() => setConfigOpen(false)}>Cancel</Button>
                <Button type="submit">
                  Save Changes
                </Button>
              </div>
            </form>
          )}
        </DialogContent>
      </Dialog>

      {/* Create Dialog */}
      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent>
          <DialogHeader><DialogTitle>Define New Semester</DialogTitle></DialogHeader>
          <form onSubmit={onCreateSemester} className="space-y-4">
            
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label>Academic Year From</Label>
                <Input name="academicYearFrom" type="number" placeholder="2025" required />
              </div>
              <div className="space-y-2">
                <Label>Academic Year To</Label>
                <Input name="academicYearTo" type="number" placeholder="2026" required />
              </div>
            </div>

            <div className="space-y-2">
              <Label>Term</Label>
              <Select name="term" required>
                <SelectTrigger><SelectValue placeholder="Select term" /></SelectTrigger>
                <SelectContent>
                  <SelectItem value="FALL">Fall</SelectItem>
                  <SelectItem value="SPRING">Spring</SelectItem>
                  <SelectItem value="SUMMER">Summer</SelectItem>
                </SelectContent>
              </Select>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label>Start Date</Label>
                <Input name="startDate" type="date" required />
              </div>
              <div className="space-y-2">
                <Label>End Date</Label>
                <Input name="endDate" type="date" required />
              </div>
            </div>
            
            <div className="flex justify-end gap-2">
              <Button variant="outline" type="button" onClick={() => setCreateOpen(false)}>Cancel</Button>
              <Button type="submit">
                  Create Semester
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
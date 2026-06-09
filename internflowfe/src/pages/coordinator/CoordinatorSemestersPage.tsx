import { useState, useEffect } from "react";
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
import { useNavigate } from "react-router-dom";
import { semesterApi,SemesterDTO } from "@/api/semesterApi";
import { useAuth } from "@/contexts/AuthContext";

export default function CoordinatorSemestersPage() {
  const navigate = useNavigate();
  
  // State'ler
  const [semesters, setSemesters] = useState<SemesterDTO[]>([]);
  const [configOpen, setConfigOpen] = useState(false);
  const [selected, setSelected] = useState<SemesterDTO | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [dateError, setDateError] = useState("");
  const [isLoading, setIsLoading] = useState(true);

  // Component yüklendiğinde verileri çek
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
    } finally {
      setIsLoading(false);
    }
  };

  const onToggleStatus = async (id: string | undefined) => {
    if (!id) return;
    try {
      await semesterApi.toggleStatus(id);
      // Başarılı olursa listeyi yenile
      loadSemesters();
    } catch (error) {
      console.error("Durum güncellenemedi:", error);
    }
  };

  const onSaveConfig = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected || !selected.id) return; // Seçili dönem yoksa iptal et

    const fd = new FormData(e.currentTarget as HTMLFormElement);
    const start = fd.get("startDate") as string;
    const end = fd.get("endDate") as string;

    if (end < start) { 
      setDateError("End Date cannot be earlier than Start Date."); 
      return; 
    }
    setDateError("");

    try {
      // 1. Önce Tarihleri Güncelle (Backend API Çağrısı)
      await semesterApi.updateSemester(selected.id, {
        ...selected,
        startDate: start,
        endDate: end,
      });

      // 2. Eğer dosya ve ders kodu varsa, Dosyayı Yükle
      const file = fd.get("studentFile") as File;
      const courseCode = fd.get("courseCode") as string;

      if (file && file.size > 0 && courseCode && selected.id) {
        await semesterApi.uploadStudents(file, courseCode,selected.id);
        console.log("Öğrenciler başarıyla yüklendi!");
      }

      // Her şey başarılıysa listeyi yenile ve modalı kapat
      loadSemesters();
      setConfigOpen(false);

    } catch (error) {
      console.error("Konfigürasyon kaydedilemedi:", error);
      setDateError("Kaydetme işlemi başarısız oldu.");
    }
  };
  const onDeleteSemester = async (id: string) => {
  if (!confirm("Are you sure? This will also delete all student enrollments for this semester.")) return;
  
  try {
    await semesterApi.deleteSemester(id);
    loadSemesters(); // Listeyi yenile
  } catch (error) {
    console.error("Dönem silinemedi:", error);
    alert("Dönem silinirken bir hata oluştu. Üzerinde aktif stajlar olabilir.");
  }
};

  const { userId } = useAuth();
  const onCreateSemester = async (e: React.FormEvent) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget as HTMLFormElement);
    
    // Form verilerini Entity'e uygun hale getiriyoruz
    const newSemester: SemesterDTO = {
      academicYearFrom: parseInt(fd.get("academicYearFrom") as string),
      academicYearTo: parseInt(fd.get("academicYearTo") as string),
      term: fd.get("term") as "FALL" | "SPRING" | "SUMMER",
      startDate: fd.get("startDate") as string,
      endDate: fd.get("endDate") as string,
      active: true // Varsayılan olarak aktif başlasın
    };

    try {
      await semesterApi.createSemester(newSemester,userId || "");
      setCreateOpen(false);
      loadSemesters(); // Listeyi yenile
    } catch (error) {
      console.error("Dönem oluşturulamadı:", error);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Semesters</h1>
          <p className="text-muted-foreground">Define semesters, configure deadlines, and upload student lists.</p>
        </div>
        <Button onClick={() => setCreateOpen(true)}><Plus className="mr-2 h-4 w-4" />New Semester</Button>
      </div>

      <Card>
        <CardContent className="pt-6">
          {isLoading ? (
            <p>Loading semesters...</p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Semester</TableHead>
                  <TableHead>Total Students</TableHead>
                  <TableHead>Dates</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead className="w-12"></TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {semesters.map((sem) => (
                  <TableRow key={sem.id} className="cursor-pointer" onClick={() => navigate(`/coordinator/students?semester=${sem.id}`)}>
                    <TableCell className="font-medium">
                      {sem.term} {sem.academicYearFrom}-{sem.academicYearTo}
                    </TableCell>
                    <TableCell>0</TableCell> {/* Backend'de enrollment count dönene kadar 0 */}
                    <TableCell>{sem.startDate} / {sem.endDate}</TableCell>
                    <TableCell onClick={(e) => e.stopPropagation()}>
                      <div className="flex items-center gap-2">
                        <Switch 
                          checked={sem.active} 
                          onCheckedChange={() => onToggleStatus(sem.id)} 
                        />
                        <Badge 
                          variant={sem.active ? "default" : "secondary"} 
                          className={sem.active ? "bg-success text-success-foreground" : ""}
                        >
                          {sem.active ? "Active" : "Archived"}
                        </Badge>
                      </div>
                    </TableCell>
                    <TableCell onClick={(e) => e.stopPropagation()}>
                      <DropdownMenu>
                        <DropdownMenuTrigger asChild>
                          <Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button>
                        </DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                          <DropdownMenuItem onClick={() => { setSelected(sem); setConfigOpen(true); setDateError(""); }}>
                            Configure
                          </DropdownMenuItem>
                          <DropdownMenuItem 
                            className="text-destructive focus:text-destructive" 
                            onClick={() => onDeleteSemester(sem.id!)}
                          >
                            Delete Semester
                        </DropdownMenuItem>
                        </DropdownMenuContent>
                      </DropdownMenu>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>

      {/* KONFİGÜRASYON VE DOSYA YÜKLEME MODALI */}
      <Dialog open={configOpen} onOpenChange={setConfigOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Configure: {selected?.term} {selected?.academicYearFrom}-{selected?.academicYearTo}</DialogTitle>
          </DialogHeader>
          {selected && (
            <form key={selected.id} onSubmit={onSaveConfig} className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-2">
                  <Label>Start Date</Label>
                  <Input name="startDate" type="date" defaultValue={selected.startDate} />
                </div>
                <div className="space-y-2">
                  <Label>End Date</Label>
                  <Input name="endDate" type="date" defaultValue={selected.endDate} />
                </div>
              </div>
              {dateError && <p className="text-sm text-destructive">{dateError}</p>}
              
              <div className="space-y-2">
                  <Label>Upload Student List</Label>
                  <Select name="courseCode">
                    <SelectTrigger>
                      <SelectValue placeholder="Select course" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="bbm325">BBM325</SelectItem>
                      <SelectItem value="bbm425">BBM425</SelectItem>
                      <SelectItem value="ain325">AIN325</SelectItem> {/* Value hataları düzeltildi */}
                      <SelectItem value="ain425">AIN425</SelectItem>
                    </SelectContent>
                  </Select>
                  <Input type="file" name="studentFile" accept=".csv, .xlsx, .xls" />
               </div>
              <div className="flex justify-end gap-2">
                <Button variant="outline" type="button" onClick={() => setConfigOpen(false)}>Cancel</Button>
                <Button type="submit">Save Changes</Button>
              </div>
            </form>
          )}
        </DialogContent>
      </Dialog>

      {/* YENİ DÖNEM OLUŞTURMA MODALI */}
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
              <Button type="submit">Create Semester</Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
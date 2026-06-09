import { useState, useEffect } from "react";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription } from "@/components/ui/dialog";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { MoreHorizontal, Plus, AlertTriangle } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { useInternships } from "@/contexts/InternshipContext";
import { useAuth } from "@/contexts/AuthContext";
import { startInternship, getEnrolledCourses, InternshipStartRequest } from "@/api/internshipApi";
import { toast } from "sonner";
import { INTERNSHIP_FIELDS } from "@/lib/internshipFieldConstants";

const statusStyles: Record<string, string> = {
  APPROVED: "bg-green-500 text-white",
  ONGOING: "bg-blue-500 text-white",
  REJECTED: "bg-red-500 text-white",
  COORDINATOR_REVISION_REQUESTED: "bg-yellow-500 text-black",
  SUPERVISOR_REVISION_REQUESTED: "bg-yellow-500 text-black",
};

const emptyForm: Partial<InternshipStartRequest> = {
  courseCode: "",
  startDate: "",
  endDate: "",
  workingDayCount: 20,
  companyName: "",
  supervisorEmail: "",
  supervisorFirstName: "",
  supervisorLastName: "",
  field: "",
};

export default function StudentInternshipsPage() {
  const navigate = useNavigate();
  const [addOpen, setAddOpen] = useState(false);
  const { internships, fetchInternships, addInternship, isLoading } = useInternships();
  const { userId } = useAuth();

  const deadline = "30.05.2026";

  const [enrolledCourses, setEnrolledCourses] = useState<string[]>([]);

  useEffect(() => {
    fetchInternships(userId);
    if (userId) {
      getEnrolledCourses(userId)
        .then((courses) => setEnrolledCourses(courses))
        .catch((err) => console.error("Failed to fetch enrolled courses", err));
    }
  }, [fetchInternships, userId]);

  const [formData, setFormData] = useState<Partial<InternshipStartRequest>>(emptyForm);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const onAddInternship = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!userId) {
      toast.error("User not authenticated.");
      return;
    }
    if ((formData.workingDayCount ?? 0) < 20 || (formData.workingDayCount ?? 0) > 40) {
      toast.error("Working day count must be between 20 and 40.");
      return;
    }

    setIsSubmitting(true);
    try {
      const newInternship = await startInternship({
        ...formData,
        studentId: userId,
      } as InternshipStartRequest);

      addInternship(newInternship);
      toast.success("Internship application started successfully!");
      setAddOpen(false);
      setFormData(emptyForm);
    } catch (err: any) {
      const msg = err.response?.data?.message || "Failed to start internship.";
      toast.error(msg);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: name === "workingDayCount" ? parseInt(value) || 0 : value,
    }));
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">My Internships</h1>
          <p className="text-muted-foreground">View and manage your internship records.</p>
        </div>
        <Button onClick={() => setAddOpen(true)}>
          <Plus className="mr-2 h-4 w-4" />
          Add Internship
        </Button>
      </div>

      {/* Deadline Banner */}
      <Card className="border-warning/50 bg-warning/5">
        <CardContent className="py-3 flex items-center gap-3">
          <AlertTriangle className="h-5 w-5 text-warning" />
          <p className="text-sm font-medium">
            Submission Deadline: <span className="text-foreground font-bold">{deadline}</span>
          </p>
        </CardContent>
      </Card>

      <Card>
        <CardContent className="pt-6">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Company</TableHead>
                <TableHead>Start Date</TableHead>
                <TableHead>End Date</TableHead>
                <TableHead>Course</TableHead>
                <TableHead>Status</TableHead>
                <TableHead className="w-12"></TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {internships.map((intern) => (
                <TableRow key={intern.id}>
                  <TableCell className="font-medium">{intern.companyName}</TableCell>
                  <TableCell>{intern.startDate}</TableCell>
                  <TableCell>{intern.endDate}</TableCell>
                  <TableCell>{intern.courseCode || "N/A"}</TableCell>
                  <TableCell>
                    <Popover>
                      <PopoverTrigger>
                        <Badge
                          className={`cursor-pointer ${statusStyles[intern.status] || "bg-slate-500"}`}
                        >
                          {intern.status.replace(/_/g, " ")}
                        </Badge>
                      </PopoverTrigger>
                      <PopoverContent className="w-72">
                        <h4 className="font-semibold capitalize mb-1">Status Details</h4>
                        <p className="text-sm text-muted-foreground">
                          {intern.status === "ONGOING"
                            ? "You are currently working on your report. Don't forget to save drafts!"
                            : "Check with your coordinator for details."}
                        </p>
                      </PopoverContent>
                    </Popover>
                  </TableCell>
                  <TableCell>
                    <DropdownMenu>
                      <DropdownMenuTrigger asChild>
                        <Button variant="ghost" size="icon">
                          <MoreHorizontal className="h-4 w-4" />
                        </Button>
                      </DropdownMenuTrigger>
                      <DropdownMenuContent align="end">
                        <DropdownMenuItem onClick={() => navigate(`/student/report/${intern.id}`)}>
                          See your report
                        </DropdownMenuItem>
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </TableCell>
                </TableRow>
              ))}
              {!isLoading && internships.length === 0 && (
                <TableRow>
                  <TableCell colSpan={6} className="text-center text-muted-foreground py-12">
                    No internship records found. Click "Add Internship" to start.
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      {/* Add Internship Dialog */}
      <Dialog open={addOpen} onOpenChange={setAddOpen}>
        <DialogContent className="max-w-md max-h-[90vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>Add New Internship</DialogTitle>
            <DialogDescription>Enter your internship details.</DialogDescription>
          </DialogHeader>
          <form onSubmit={onAddInternship} className="space-y-4">
            {/* Course */}
            <div className="space-y-2">
              <label className="text-sm font-medium">Course</label>
              <select
                name="courseCode"
                value={formData.courseCode}
                onChange={handleInputChange}
                className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                required
              >
                <option value="" disabled>Select a course</option>
                {enrolledCourses.map((course) => (
                  <option key={course} value={course}>{course}</option>
                ))}
              </select>
            </div>

            {/* Internship Field — driven from central constants */}
            <div className="space-y-2">
              <label className="text-sm font-medium">Internship Field</label>
              <select
                name="field"
                value={formData.field}
                onChange={handleInputChange}
                className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                required
              >
                <option value="" disabled>Select an area</option>
                {INTERNSHIP_FIELDS.map((f) => (
                  <option key={f.value} value={f.value}>{f.label}</option>
                ))}
              </select>
            </div>

            {/* Company */}
            <div className="space-y-2">
              <label className="text-sm font-medium">Company Name</label>
              <input
                name="companyName"
                value={formData.companyName}
                onChange={handleInputChange}
                className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                required
              />
            </div>

            {/* Supervisor Name */}
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <label className="text-sm font-medium">Supervisor First Name</label>
                <input
                  name="supervisorFirstName"
                  value={formData.supervisorFirstName}
                  onChange={handleInputChange}
                  className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  required
                />
              </div>
              <div className="space-y-2">
                <label className="text-sm font-medium">Supervisor Last Name</label>
                <input
                  name="supervisorLastName"
                  value={formData.supervisorLastName}
                  onChange={handleInputChange}
                  className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  required
                />
              </div>
            </div>

            {/* Supervisor Email */}
            <div className="space-y-2">
              <label className="text-sm font-medium">Supervisor Email</label>
              <input
                name="supervisorEmail"
                type="email"
                value={formData.supervisorEmail}
                onChange={handleInputChange}
                className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                required
              />
            </div>

            {/* Dates */}
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <label className="text-sm font-medium">Start Date</label>
                <input
                  name="startDate"
                  type="date"
                  value={formData.startDate}
                  onChange={handleInputChange}
                  className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  required
                />
              </div>
              <div className="space-y-2">
                <label className="text-sm font-medium">End Date</label>
                <input
                  name="endDate"
                  type="date"
                  value={formData.endDate}
                  onChange={handleInputChange}
                  className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                  required
                />
              </div>
            </div>

            {/* Working Days */}
            <div className="space-y-2">
              <label className="text-sm font-medium">Working Day Count</label>
              <input
                name="workingDayCount"
                type="number"
                min="20"
                max="40"
                value={formData.workingDayCount}
                onChange={handleInputChange}
                className="flex h-10 w-full rounded-md border bg-background px-3 py-2 text-sm"
                required
              />
            </div>

            <div className="flex justify-end gap-2 mt-4">
              <Button variant="outline" type="button" onClick={() => setAddOpen(false)} disabled={isSubmitting}>
                Cancel
              </Button>
              <Button type="submit" disabled={isSubmitting}>
                {isSubmitting ? "Submitting..." : "Submit"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}

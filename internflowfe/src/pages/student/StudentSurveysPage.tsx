import { useState } from "react";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { AlertCircle } from "lucide-react";

interface Survey {
  id: string;
  company: string;
  course: string;
  status: "completed" | "not_completed";
  responses?: Record<string, string>;
}

const mockSurveys: Survey[] = [
  { id: "1", company: "TechCorp Inc.", course: "BBM325", status: "completed", responses: { overall: "Great experience with supportive mentorship.", improvements: "Could have more structured onboarding.", recommendation: "Yes, I would recommend." } },
  { id: "2", company: "Innovate Solutions", course: "BBM425", status: "not_completed" },
];

const surveyFields = [
  { key: "overall", label: "Overall Experience" },
  { key: "improvements", label: "Suggested Improvements" },
  { key: "recommendation", label: "Would you recommend this company?" },
];

export default function StudentSurveysPage() {
  const [selectedSurvey, setSelectedSurvey] = useState<Survey | null>(null);
  const [responses, setResponses] = useState<Record<string, string>>({});
  const [errors, setErrors] = useState<string[]>([]);

  const openSurvey = (survey: Survey) => {
    setSelectedSurvey(survey);
    setResponses(survey.responses || {});
    setErrors([]);
  };

  const onSubmit = () => {
    const empty = surveyFields.filter((f) => !responses[f.key]?.trim()).map((f) => f.key);
    if (empty.length > 0) { setErrors(empty); return; }
    console.log("API: submitSurvey()", { surveyId: selectedSurvey?.id, responses });
    setSelectedSurvey(null);
  };

  const isReadOnly = selectedSurvey?.status === "completed";

  return (
    <div className="space-y-6">
      <div><h1 className="text-2xl font-bold">Feedback Surveys</h1><p className="text-muted-foreground">Complete surveys linked to your internship records.</p></div>

      {!selectedSurvey ? (
        <Card>
          <CardContent className="pt-6">
            <Table>
              <TableHeader><TableRow><TableHead>Company</TableHead><TableHead>Course</TableHead><TableHead>Status</TableHead></TableRow></TableHeader>
              <TableBody>
                {mockSurveys.map((s) => (
                  <TableRow key={s.id} className="cursor-pointer hover:bg-muted/50" onClick={() => openSurvey(s)}>
                    <TableCell className="font-medium">{s.company}</TableCell>
                    <TableCell>{s.course}</TableCell>
                    <TableCell>
                      <Badge className={s.status === "completed" ? "bg-success text-success-foreground" : "bg-muted text-muted-foreground"}>
                        {s.status === "completed" ? "Completed" : "Not Completed"}
                      </Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </CardContent>
        </Card>
      ) : (
        <Card>
          <CardContent className="pt-6 space-y-6">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-lg font-semibold">{selectedSurvey.company}</h2>
                <p className="text-sm text-muted-foreground">{selectedSurvey.course}</p>
              </div>
              <Button variant="ghost" onClick={() => setSelectedSurvey(null)}>← Back</Button>
            </div>
            {errors.length > 0 && (
              <div className="flex items-center gap-2 rounded-md bg-destructive/10 p-3 text-sm text-destructive">
                <AlertCircle className="h-4 w-4" /> Please fill in all required fields.
              </div>
            )}
            {surveyFields.map((f) => (
              <div key={f.key} className="space-y-2">
                <Label className={errors.includes(f.key) ? "text-destructive" : ""}>{f.label} *</Label>
                <Textarea
                  rows={3}
                  value={responses[f.key] || ""}
                  onChange={(e) => setResponses((r) => ({ ...r, [f.key]: e.target.value }))}
                  readOnly={isReadOnly}
                  className={`${errors.includes(f.key) ? "border-destructive" : ""} ${isReadOnly ? "bg-muted" : ""}`}
                />
              </div>
            ))}
            {!isReadOnly && <div className="flex justify-end"><Button onClick={onSubmit}>Submit</Button></div>}
            {isReadOnly && <p className="text-sm text-muted-foreground text-center">This survey has already been completed. Responses are read-only.</p>}
          </CardContent>
        </Card>
      )}
    </div>
  );
}

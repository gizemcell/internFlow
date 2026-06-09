import { useEffect, useState } from "react";
import { Faq, faqApi } from "@/api/faqApi";
import { useAuth } from "@/contexts/AuthContext";
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from "@/components/ui/accordion";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Pencil, Plus, Trash2 } from "lucide-react";

const getApiErrorMessage = (err: unknown, fallback: string) => {
  if (typeof err === "object" && err !== null && "response" in err) {
    const response = (err as { response?: { data?: { message?: string } } }).response;
    return response?.data?.message || fallback;
  }

  return fallback;
};

export default function CoordinatorFAQPage() {
  const { userId } = useAuth();
  const [faqs, setFaqs] = useState<Faq[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [createOpen, setCreateOpen] = useState(false);
  const [editingFaq, setEditingFaq] = useState<Faq | null>(null);
  const [faqToDelete, setFaqToDelete] = useState<Faq | null>(null);
  const [question, setQuestion] = useState("");
  const [answer, setAnswer] = useState("");
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const fetchFaqs = async () => {
    try {
      setLoading(true);
      setError("");
      const data = await faqApi.getFaqs();
      setFaqs(data);
    } catch (err) {
      console.error("Failed to fetch FAQs:", err);
      setError("FAQ entries could not be loaded.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchFaqs();
  }, []);

  const resetForm = () => {
    setQuestion("");
    setAnswer("");
    setFormError("");
    setEditingFaq(null);
  };

  const onOpenChange = (open: boolean) => {
    setCreateOpen(open);
    if (!open) resetForm();
  };

  const openCreateDialog = () => {
    resetForm();
    setCreateOpen(true);
  };

  const openEditDialog = (faq: Faq) => {
    setEditingFaq(faq);
    setQuestion(faq.question);
    setAnswer(faq.answer);
    setFormError("");
    setCreateOpen(true);
  };

  const onSaveFAQ = async (e: React.FormEvent) => {
    e.preventDefault();

    const trimmedQuestion = question.trim();
    const trimmedAnswer = answer.trim();

    if (!trimmedQuestion || !trimmedAnswer) {
      setFormError("Question and answer are required.");
      return;
    }

    if (!userId) {
      setFormError("You must be logged in as a coordinator to manage FAQ entries.");
      return;
    }

    try {
      setSubmitting(true);
      setFormError("");
      const request = {
        question: trimmedQuestion,
        answer: trimmedAnswer,
      };

      if (editingFaq) {
        await faqApi.updateFaq(editingFaq.id, userId, request);
      } else {
        await faqApi.createFaq(userId, request);
      }

      setCreateOpen(false);
      resetForm();
      await fetchFaqs();
    } catch (err: unknown) {
      console.error("Failed to save FAQ:", err);
      setFormError(getApiErrorMessage(err, "FAQ entry could not be saved."));
    } finally {
      setSubmitting(false);
    }
  };

  const onDeleteFAQ = async (e: React.MouseEvent<HTMLButtonElement>) => {
    e.preventDefault();

    if (!faqToDelete) return;

    if (!userId) {
      setError("You must be logged in as a coordinator to delete FAQ entries.");
      setFaqToDelete(null);
      return;
    }

    try {
      setDeleting(true);
      setError("");
      await faqApi.deleteFaq(faqToDelete.id, userId);
      setFaqToDelete(null);
      await fetchFaqs();
    } catch (err: unknown) {
      console.error("Failed to delete FAQ:", err);
      setError(getApiErrorMessage(err, "FAQ entry could not be deleted."));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="mx-auto w-full max-w-3xl min-w-0 space-y-6">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Frequently Asked Questions</h1>
          <p className="text-muted-foreground">View and publish FAQ entries for students.</p>
        </div>
        <Button size="icon" onClick={openCreateDialog} aria-label="Add FAQ entry">
          <Plus className="h-4 w-4" />
        </Button>
      </div>

      <Card className="max-w-full overflow-hidden">
        <CardContent className="min-w-0 max-w-full pt-6">
          {loading ? (
            <p className="text-center text-muted-foreground py-8">Loading FAQ entries...</p>
          ) : error ? (
            <p className="text-center text-destructive py-8">{error}</p>
          ) : faqs.length === 0 ? (
            <p className="text-center text-muted-foreground py-8">No FAQ entries available.</p>
          ) : (
            <Accordion type="single" collapsible className="min-w-0 max-w-full space-y-2">
              {faqs.map((faq) => (
                <AccordionItem key={faq.id} value={String(faq.id)} className="min-w-0 max-w-full overflow-hidden border rounded-lg px-4">
                  <div className="flex min-w-0 max-w-full items-center gap-2">
                    <AccordionTrigger className="min-w-0 max-w-full flex-1 text-left whitespace-normal">
                      <span className="block min-w-0 max-w-full flex-1 whitespace-normal [overflow-wrap:anywhere]">{faq.question}</span>
                    </AccordionTrigger>
                    <div className="flex shrink-0 items-center gap-1">
                      <Button
                        variant="ghost"
                        size="icon"
                        onClick={() => openEditDialog(faq)}
                        aria-label="Edit FAQ entry"
                      >
                        <Pencil className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        onClick={() => setFaqToDelete(faq)}
                        aria-label="Delete FAQ entry"
                      >
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </div>
                  </div>
                  <AccordionContent className="max-w-full whitespace-pre-wrap [overflow-wrap:anywhere] text-muted-foreground">{faq.answer}</AccordionContent>
                </AccordionItem>
              ))}
            </Accordion>
          )}
        </CardContent>
      </Card>

      <Dialog open={createOpen} onOpenChange={onOpenChange}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{editingFaq ? "Edit FAQ Entry" : "New FAQ Entry"}</DialogTitle>
          </DialogHeader>
          <form onSubmit={onSaveFAQ} className="space-y-4">
            {formError && <p className="text-sm text-destructive">{formError}</p>}
            <div className="space-y-2">
              <Label htmlFor="faq-question">Question</Label>
              <Input
                id="faq-question"
                value={question}
                onChange={(e) => setQuestion(e.target.value)}
                required
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="faq-answer">Answer</Label>
              <Textarea
                id="faq-answer"
                rows={4}
                value={answer}
                onChange={(e) => setAnswer(e.target.value)}
                required
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button variant="outline" type="button" onClick={() => onOpenChange(false)}>
                Cancel
              </Button>
              <Button type="submit" disabled={submitting}>
                {submitting ? (editingFaq ? "Saving..." : "Publishing...") : editingFaq ? "Save" : "Publish"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <AlertDialog open={!!faqToDelete} onOpenChange={(open) => !open && setFaqToDelete(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Delete FAQ Entry</AlertDialogTitle>
            <AlertDialogDescription>
              This FAQ entry will be removed from the student FAQ page.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel disabled={deleting}>Cancel</AlertDialogCancel>
            <AlertDialogAction onClick={onDeleteFAQ} disabled={deleting}>
              {deleting ? "Deleting..." : "Delete"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}

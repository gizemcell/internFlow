import { useState } from "react";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from "@/components/ui/accordion";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { Label } from "@/components/ui/label";
import { Plus, MoreHorizontal } from "lucide-react";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";

interface FAQItem {
  id: string;
  question: string;
  answer: string;
}

const mockFAQs: FAQItem[] = [
  { id: "1", question: "How do I submit my internship report?", answer: "Navigate to 'My Internships', click the '...' icon on your internship row, and select 'See your report'. Fill in all required sections and click 'Submit'." },
  { id: "2", question: "What documents are required for internship?", answer: "You need to submit an internship report, have your supervisor fill the result document, and complete the feedback survey." },
  { id: "3", question: "What happens if I miss the submission deadline?", answer: "Late submissions are not accepted by the system. Contact your internship coordinator immediately if you have extenuating circumstances." },
  { id: "4", question: "How are internship dates validated?", answer: "The system checks that your internship dates fall within the accepted date ranges for the semester, exclude public holidays, and meet the minimum 20 working days requirement." },
];

export default function AdminFAQPage() {
  const [faqs, setFaqs] = useState(mockFAQs);
  const [createOpen, setCreateOpen] = useState(false);
  const [editItem, setEditItem] = useState<FAQItem | null>(null);

  const onCreateFAQ = (e: React.FormEvent) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget as HTMLFormElement);
    console.log("API: createFAQ()", Object.fromEntries(fd));
    setCreateOpen(false);
  };

  const onEditFAQ = (e: React.FormEvent) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget as HTMLFormElement);
    console.log("API: updateFAQ()", { id: editItem?.id, ...Object.fromEntries(fd) });
    setEditItem(null);
  };

  const onDeleteFAQ = (id: string) => {
    if (confirm("Are you sure you want to delete this FAQ entry?")) {
      console.log("API: deleteFAQ()", { id });
      setFaqs((f) => f.filter((item) => item.id !== id));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Content Management</h1>
          <p className="text-muted-foreground">Manage FAQ entries, announcements, and help content.</p>
        </div>
        <Button onClick={() => setCreateOpen(true)}><Plus className="mr-2 h-4 w-4" />Add Entry</Button>
      </div>

      <Tabs defaultValue="faq">
        <TabsList>
          <TabsTrigger value="faq">FAQ</TabsTrigger>
          <TabsTrigger value="announcements">Announcements</TabsTrigger>
          <TabsTrigger value="help">Help Content</TabsTrigger>
        </TabsList>

        <TabsContent value="faq">
          <Card>
            <CardContent className="pt-6">
              <Accordion type="single" collapsible className="space-y-2">
                {faqs.map((faq) => (
                  <AccordionItem key={faq.id} value={faq.id} className="border rounded-lg px-4">
                    <div className="flex items-center">
                      <AccordionTrigger className="flex-1 text-left">{faq.question}</AccordionTrigger>
                      <DropdownMenu>
                        <DropdownMenuTrigger asChild><Button variant="ghost" size="icon" className="shrink-0 ml-2"><MoreHorizontal className="h-4 w-4" /></Button></DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                          <DropdownMenuItem onClick={() => setEditItem(faq)}>Edit</DropdownMenuItem>
                          <DropdownMenuItem className="text-destructive" onClick={() => onDeleteFAQ(faq.id)}>Delete</DropdownMenuItem>
                        </DropdownMenuContent>
                      </DropdownMenu>
                    </div>
                    <AccordionContent className="text-muted-foreground">{faq.answer}</AccordionContent>
                  </AccordionItem>
                ))}
              </Accordion>
              {faqs.length === 0 && <p className="text-center text-muted-foreground py-8">No FAQ entries available.</p>}
            </CardContent>
          </Card>
        </TabsContent>
        <TabsContent value="announcements"><Card><CardContent className="pt-6 text-center text-muted-foreground py-8">Announcements management coming soon.</CardContent></Card></TabsContent>
        <TabsContent value="help"><Card><CardContent className="pt-6 text-center text-muted-foreground py-8">Help content management coming soon.</CardContent></Card></TabsContent>
      </Tabs>

      {/* Create FAQ */}
      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent>
          <DialogHeader><DialogTitle>New FAQ Entry</DialogTitle></DialogHeader>
          <form onSubmit={onCreateFAQ} className="space-y-4">
            <div className="space-y-2"><Label>Question</Label><Input name="question" required /></div>
            <div className="space-y-2"><Label>Answer</Label><Textarea name="answer" rows={4} required /></div>
            <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setCreateOpen(false)}>Cancel</Button><Button type="submit">Publish</Button></div>
          </form>
        </DialogContent>
      </Dialog>

      {/* Edit FAQ */}
      <Dialog open={!!editItem} onOpenChange={() => setEditItem(null)}>
        <DialogContent>
          <DialogHeader><DialogTitle>Edit FAQ Entry</DialogTitle></DialogHeader>
          {editItem && (
            <form onSubmit={onEditFAQ} className="space-y-4">
              <div className="space-y-2"><Label>Question</Label><Input name="question" defaultValue={editItem.question} required /></div>
              <div className="space-y-2"><Label>Answer</Label><Textarea name="answer" defaultValue={editItem.answer} rows={4} required /></div>
              <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setEditItem(null)}>Cancel</Button><Button type="submit">Save Changes</Button></div>
            </form>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

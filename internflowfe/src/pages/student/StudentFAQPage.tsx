import { useEffect, useState } from "react";
import { Card, CardContent } from "@/components/ui/card";
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from "@/components/ui/accordion";
import { Faq, faqApi } from "@/api/faqApi";

export default function StudentFAQPage() {
  const [faqs, setFaqs] = useState<Faq[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const fetchFaqs = async () => {
      try {
        setLoading(true);
        setError("");
        const data = await faqApi.getFaqs();
        setFaqs(data);
      } catch (err) {
        console.error("Failed to fetch FAQs:", err);
        setError("FAQ content could not be loaded.");
      } finally {
        setLoading(false);
      }
    };

    fetchFaqs();
  }, []);

  return (
    <div className="mx-auto w-full max-w-3xl min-w-0 space-y-6">
      <div><h1 className="text-2xl font-bold">Frequently Asked Questions</h1><p className="text-muted-foreground">Quick guidance about internship procedures, documents, and deadlines.</p></div>
      <Card className="max-w-full overflow-hidden">
        <CardContent className="min-w-0 max-w-full pt-6">
          {loading ? (
            <p className="text-center text-muted-foreground py-8">Loading FAQ content...</p>
          ) : error ? (
            <p className="text-center text-destructive py-8">{error}</p>
          ) : faqs.length === 0 ? (
            <p className="text-center text-muted-foreground py-8">No FAQ content is currently available.</p>
          ) : (
            <Accordion type="single" collapsible className="min-w-0 max-w-full space-y-2">
              {faqs.map((faq) => (
                <AccordionItem key={faq.id} value={String(faq.id)} className="min-w-0 max-w-full overflow-hidden border rounded-lg px-4">
                  <AccordionTrigger className="min-w-0 max-w-full text-left whitespace-normal">
                    <span className="block min-w-0 max-w-full flex-1 whitespace-normal [overflow-wrap:anywhere]">{faq.question}</span>
                  </AccordionTrigger>
                  <AccordionContent className="max-w-full whitespace-pre-wrap [overflow-wrap:anywhere] text-muted-foreground">{faq.answer}</AccordionContent>
                </AccordionItem>
              ))}
            </Accordion>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

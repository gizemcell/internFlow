import React, { createContext, useContext, useState, ReactNode, useCallback } from "react";
import * as FeedbackApi from "@/api/feedbackApi";

export interface Feedback {
  id: number;
  message: string;
  createdAt: string;
  coordinatorId: number;
}

interface FeedbackContextType {
  feedbacks: Feedback[];
  isSubmitting: boolean;
  isLoading: boolean;
  fetchFeedbacks: (reportId: string) => Promise<void>;
  approveReport: (reportId: string, message: string) => Promise<void>;
  requestRevision: (reportId: string, message: string) => Promise<void>;
}

const FeedbackContext = createContext<FeedbackContextType | undefined>(undefined);

export function FeedbackProvider({ children }: { children: ReactNode }) {
  const [feedbacks, setFeedbacks] = useState<Feedback[]>([]);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isLoading, setIsLoading] = useState(false);

  const fetchFeedbacks = useCallback(async (reportId: string) => {
    setIsLoading(true);
    try {
      const response = await FeedbackApi.getReportFeedbacks(reportId);
      setFeedbacks(response.data);
    } catch (err) {
      console.error("Feedbacks fetch error:", err);
    } finally {
      setIsLoading(false);
    }
  }, []);

  const approveReport = async (reportId: string, message: string) => {
    setIsSubmitting(true);
    try { await FeedbackApi.approveReport(reportId, message); }
    finally { setIsSubmitting(false); }
  };

  const requestRevision = async (reportId: string, message: string) => {
    setIsSubmitting(true);
    try { await FeedbackApi.requestRevision(reportId, message); }
    finally { setIsSubmitting(false); }
  };

return (
    <FeedbackContext.Provider value={{ 
      feedbacks, isSubmitting, isLoading, 
      fetchFeedbacks, approveReport, requestRevision 
    }}>
      {children}
    </FeedbackContext.Provider>
  );
}

export const useFeedback = () => {
  const context = useContext(FeedbackContext);
  if (!context) throw new Error("useFeedback must be used within FeedbackProvider");
  return context;
};
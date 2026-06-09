import React, { createContext, useContext, useState, useCallback, ReactNode } from "react";
import * as InternshipApi from "@/api/internshipApi";

interface InternshipContextType {
  internships: InternshipApi.Internship[];
  isLoading: boolean;
  error: string | null;
  fetchInternships: (studentId: string) => Promise<void>;
  fetchInternshipsForSupervisor: (supervisorId: string) => Promise<void>;
  addInternship: (internship: InternshipApi.Internship) => void;
}

const InternshipContext = createContext<InternshipContextType | undefined>(undefined);

export function InternshipProvider({ children }: { children: ReactNode }) {
  const [internships, setInternships] = useState<InternshipApi.Internship[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  const fetchInternships = useCallback(async (studentId: string) => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await InternshipApi.getStudentInternships(studentId);
      console.log(data)
      setInternships(data);
    } catch (err: any) {
      setError("Stajlar yüklenirken bir hata oluştu.");
      console.error(err);
    } finally {
      setIsLoading(false);
    }
  }, []);

    const fetchInternshipsForSupervisor = useCallback(async (supervisorId: string) => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await InternshipApi.getSupervisorInterns(supervisorId);
      setInternships(data);
    } catch (err: any) {
      setError("Stajlar yüklenirken bir hata oluştu.");
      console.error(err);
    } finally {
      setIsLoading(false);
    }
  }, []);

  const addInternship = useCallback((internship: InternshipApi.Internship) => {
    setInternships((prev) => [...prev, internship]);
  }, []);

  return (
    <InternshipContext.Provider value={{ internships, isLoading, error, fetchInternships, fetchInternshipsForSupervisor, addInternship }}>
      {children}
    </InternshipContext.Provider>
  );
}

export const useInternships = () => {
  const context = useContext(InternshipContext);
  if (!context) {
    throw new Error("useInternships must be used within an InternshipProvider");
  }
  return context;
};
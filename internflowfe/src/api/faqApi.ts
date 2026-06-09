import axiosClient from "./axiosClient";

export interface Faq {
  id: number;
  question: string;
  answer: string;
  authorId: string;
  authorName: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateFaqRequest {
  question: string;
  answer: string;
}

export type UpdateFaqRequest = CreateFaqRequest;

export const faqApi = {
  getFaqs: async (): Promise<Faq[]> => {
    const { data } = await axiosClient.get<Faq[]>("/api/v1/faqs");
    return data;
  },

  createFaq: async (authorId: string, request: CreateFaqRequest): Promise<Faq> => {
    const { data } = await axiosClient.post<Faq>("/api/v1/faqs", request, {
      params: { authorId },
    });
    return data;
  },

  updateFaq: async (id: number, authorId: string, request: UpdateFaqRequest): Promise<Faq> => {
    const { data } = await axiosClient.put<Faq>(`/api/v1/faqs/${id}`, request, {
      params: { authorId },
    });
    return data;
  },

  deleteFaq: async (id: number, authorId: string): Promise<void> => {
    await axiosClient.delete(`/api/v1/faqs/${id}`, {
      params: { authorId },
    });
  },
};

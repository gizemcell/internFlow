import axiosClient from "./axiosClient";

export const approveReport = (reportId: string | number, message: string) =>
  axiosClient.post(`/api/v1/feedbacks/reports/${reportId}`, { message });

export const requestRevision = (reportId: string | number, message: string) =>
  axiosClient.post(`/api/reports/${reportId}/feedbacks/revision`, { message });

export const getReportFeedbacks = (reportId: string | number) =>
  axiosClient.get(`/api/reports/${reportId}/feedbacks`);

export const submitFeedback = (reportId: string, message: string, status: 'APPROVED' | 'COORDINATOR_REVISION_REQUESTED' | 'SUPERVISOR_REVISION_REQUESTED') => {
  const session = localStorage.getItem("user_session");
  const user = session ? JSON.parse(session) : null;
  console.log(user.userId)
  axiosClient.post(`/api/v1/feedbacks/reports/${reportId}/review`, { message, status, reviewerId: user?.userId });
}
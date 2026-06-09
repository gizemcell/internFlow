import axiosClient from "./axiosClient";

export const getStudentGraduationEligibility = async (studentNumber: number) => {
  const response = await axiosClient.get(`/api/v1/students/${studentNumber}/graduation-eligibility`);
  return response.data;
};
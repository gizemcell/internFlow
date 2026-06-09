import axiosClient from "./axiosClient";

/**
 * Uploads a CSV/Excel file of eligible students for a specific course and semester.
 */
export const uploadEligibleStudents = async (semesterId: string, courseCode: string, file: File) => {
  // 1. Create a FormData object to package the file
  const formData = new FormData();
  formData.append("file", file);
  formData.append("courseCode", courseCode);

  // 2. Send it to the backend using multipart/form-data
  const response = await axiosClient.post(
    `/api/v1/semesters/${semesterId}/students/upload`, 
    formData,
    {
      headers: {
        "Content-Type": "multipart/form-data",
      },
    }
  );
  
  return response.data;
};

export const getCoordinatorStatistics = async () => {
  const response = await axiosClient.get('/api/v1/coordinator-statistics');
  return response.data;
};
import { api } from '@/api/axios';

export interface Course {
  id: number;
  code: string;
  name: string;
  term: string;
  teacherId: number;
  teacherName: string;
  myRole?: string | null;
}

/** 课程列表（GET /api/v1/courses，登录时附带 myRole）。 */
export async function fetchCourses(): Promise<Course[]> {
  const res = await api.get<Course[]>('/v1/courses');
  return res.data;
}

/** 加入课程（POST /api/v1/courses/{id}/join）。 */
export async function joinCourse(courseId: number): Promise<void> {
  await api.post(`/v1/courses/${courseId}/join`);
}

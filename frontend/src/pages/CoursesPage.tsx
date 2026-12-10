import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, App as AntdApp, Button, Card, Space, Table, Tag, Typography } from 'antd';
import type { TableProps } from 'antd';
import { useNavigate } from 'react-router-dom';
import { fetchCourses, joinCourse, type Course } from '@/features/course/api/courseApi';
import { useAuthStore } from '@/features/auth/state/authStore';

const ROLE_LABEL: Record<string, string> = {
  STUDENT: '学生',
  TA: '助教',
  TEACHER: '教师',
  ADMIN: '管理员',
};

/** 课程页（PB-05）：浏览课程并加入，加入后即可在课程问答区提问。 */
export function CoursesPage() {
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const status = useAuthStore((state) => state.status);
  const queryClient = useQueryClient();

  const courses = useQuery({ queryKey: ['courses'], queryFn: fetchCourses });
  const join = useMutation({
    mutationFn: (courseId: number) => joinCourse(courseId),
    onSuccess: () => {
      message.success('已加入课程');
      void queryClient.invalidateQueries({ queryKey: ['courses'] });
    },
    onError: (err: unknown) => {
      message.error(err instanceof Error ? err.message : '加入课程失败');
    },
  });

  const onJoin = (course: Course) => {
    if (status !== 'authenticated') {
      navigate('/login', { state: { from: '/courses' } });
      return;
    }
    join.mutate(course.id);
  };

  const columns: NonNullable<TableProps<Course>['columns']> = [
    { title: '课程编号', dataIndex: 'code', key: 'code', width: 120 },
    { title: '课程名称', dataIndex: 'name', key: 'name' },
    { title: '学期', dataIndex: 'term', key: 'term', width: 140 },
    { title: '教师', dataIndex: 'teacherName', key: 'teacherName', width: 120 },
    {
      title: '状态',
      key: 'role',
      width: 110,
      render: (_, course) =>
        course.myRole == null ? (
          <Tag>未加入</Tag>
        ) : (
          <Tag color="green">已加入 · {ROLE_LABEL[course.myRole] ?? course.myRole}</Tag>
        ),
    },
    {
      title: '操作',
      key: 'actions',
      width: 140,
      render: (_, course) =>
        course.myRole == null ? (
          <Button
            type="primary"
            size="small"
            loading={join.isPending}
            onClick={() => onJoin(course)}
          >
            加入课程
          </Button>
        ) : (
          <Button size="small" onClick={() => navigate('/questions')}>
            去提问
          </Button>
        ),
    },
  ];

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <div>
        <Typography.Title level={3} style={{ margin: 0 }}>
          课程
        </Typography.Title>
        <Typography.Text type="secondary">
          浏览课程并加入，加入后可在对应课程的问答区提问。
        </Typography.Text>
      </div>

      {courses.isError ? (
        <Alert type="error" showIcon message="加载课程失败" description={courses.error.message} />
      ) : (
        <Card>
          <Table
            rowKey="id"
            size="small"
            columns={columns}
            dataSource={courses.data ?? []}
            loading={courses.isPending}
            pagination={false}
            locale={{ emptyText: '暂无课程' }}
          />
        </Card>
      )}
    </Space>
  );
}

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Alert,
  App as AntdApp,
  Button,
  Card,
  Col,
  Form,
  Input,
  Popconfirm,
  Row,
  Select,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd';
import type { TableProps } from 'antd';
import { useNavigate } from 'react-router-dom';
import {
  createStaff,
  disableUser,
  fetchPendingUsers,
  verifyUser,
  type AdminUser,
  type CreateStaffPayload,
} from '@/features/admin/api/adminApi';
import { formatDateTime } from '@/shared/lib/datetime';

const ROLE_LABEL: Record<string, string> = {
  STUDENT: '学生',
  TA: '助教',
  TEACHER: '教师',
  ADMIN: '管理员',
};

/**
 * 管理员后台（PB-47 / PB-40）：
 * 待认证学生列表与认证、创建教职工、禁用违规账号；内容下架入口在问题详情页。
 */
export function AdminPage() {
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const queryClient = useQueryClient();
  const [form] = Form.useForm<CreateStaffPayload>();

  const pending = useQuery({
    queryKey: ['admin', 'pending-users'],
    queryFn: fetchPendingUsers,
  });

  const verify = useMutation({
    mutationFn: (userId: number) => verifyUser(userId),
    onSuccess: () => {
      message.success('已通过校园身份认证');
      void queryClient.invalidateQueries({ queryKey: ['admin', 'pending-users'] });
    },
    onError: (err: unknown) => {
      message.error(err instanceof Error ? err.message : '认证失败');
    },
  });

  const disable = useMutation({
    mutationFn: (userId: number) => disableUser(userId),
    onSuccess: () => {
      message.success('账号已禁用，该用户的会话已全部失效');
      void queryClient.invalidateQueries({ queryKey: ['admin', 'pending-users'] });
    },
    onError: (err: unknown) => {
      message.error(err instanceof Error ? err.message : '禁用失败');
    },
  });

  const create = useMutation({
    mutationFn: (payload: CreateStaffPayload) => createStaff(payload),
    onSuccess: (id) => {
      message.success(`教职工账号已创建（ID ${id}）`);
      form.resetFields();
    },
    onError: (err: unknown) => {
      message.error(err instanceof Error ? err.message : '创建失败');
    },
  });

  const columns: NonNullable<TableProps<AdminUser>['columns']> = [
    { title: '学号 / 工号', dataIndex: 'maskedUsername', key: 'maskedUsername', width: 150 },
    { title: '姓名', dataIndex: 'displayName', key: 'displayName', width: 120 },
    {
      title: '角色',
      dataIndex: 'role',
      key: 'role',
      width: 100,
      render: (role: string) => <Tag color="blue">{ROLE_LABEL[role] ?? role}</Tag>,
    },
    {
      title: '学院 / 班级',
      key: 'college',
      render: (_, record) => `${record.college ?? '—'} / ${record.className ?? '—'}`,
    },
    {
      title: '注册时间',
      dataIndex: 'createdAt',
      key: 'createdAt',
      width: 170,
      render: (value: string) => formatDateTime(value),
    },
    {
      title: '操作',
      key: 'actions',
      width: 170,
      render: (_, record) => (
        <Space size={4}>
          <Button
            size="small"
            type="primary"
            loading={verify.isPending}
            onClick={() => verify.mutate(record.id)}
          >
            认证
          </Button>
          <Popconfirm
            title="禁用该账号？"
            description="禁用后该用户所有在线会话会立即失效。"
            okText="禁用"
            okButtonProps={{ danger: true }}
            cancelText="取消"
            onConfirm={() => disable.mutate(record.id)}
          >
            <Button size="small" danger>
              禁用
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <div>
        <Typography.Title level={3} style={{ margin: 0 }}>
          管理后台
        </Typography.Title>
        <Typography.Text type="secondary">
          认证学生、创建教职工、禁用违规账号；内容下架请进入问题详情页操作。
        </Typography.Text>
      </div>

      <Row gutter={[16, 16]}>
        <Col xs={24} xl={15}>
          <Card
            title="待认证学生"
            extra={
              <Button size="small" onClick={() => void pending.refetch()}>
                刷新
              </Button>
            }
          >
            {pending.isError ? (
              <Alert
                type="error"
                showIcon
                message="加载待认证学生失败"
                description={pending.error.message}
              />
            ) : (
              <Table
                rowKey="id"
                size="small"
                columns={columns}
                dataSource={pending.data ?? []}
                loading={pending.isPending}
                pagination={false}
                locale={{ emptyText: '暂无待认证学生' }}
                scroll={{ x: 760 }}
              />
            )}
          </Card>
        </Col>

        <Col xs={24} xl={9}>
          <Space direction="vertical" size={16} style={{ width: '100%' }}>
            <Card title="创建教职工账号">
              <Form
                form={form}
                layout="vertical"
                initialValues={{ role: 'TEACHER' }}
                onFinish={(values) => create.mutate(values)}
              >
                <Form.Item
                  label="工号"
                  name="username"
                  rules={[
                    { required: true, message: '请输入工号' },
                    { pattern: /^[A-Za-z0-9]{4,20}$/, message: '4–20 位字母或数字' },
                  ]}
                >
                  <Input placeholder="例如 T2001" maxLength={20} />
                </Form.Item>
                <Form.Item
                  label="姓名"
                  name="displayName"
                  rules={[{ required: true, message: '请输入姓名' }]}
                >
                  <Input placeholder="例如 王老师" maxLength={40} />
                </Form.Item>
                <Form.Item
                  label="邮箱"
                  name="email"
                  rules={[
                    { required: true, message: '请输入邮箱' },
                    { type: 'email', message: '邮箱格式不正确' },
                  ]}
                >
                  <Input placeholder="name@campus.edu.cn" maxLength={120} />
                </Form.Item>
                <Form.Item
                  label="初始密码"
                  name="password"
                  rules={[
                    { required: true, message: '请输入初始密码' },
                    { min: 8, max: 64, message: '8–64 位' },
                    { pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/, message: '需同时包含字母与数字' },
                  ]}
                >
                  <Input.Password placeholder="8–64 位，含字母与数字" />
                </Form.Item>
                <Form.Item label="角色" name="role" rules={[{ required: true }]}>
                  <Select
                    options={[
                      { value: 'TEACHER', label: '教师' },
                      { value: 'TA', label: '助教' },
                    ]}
                  />
                </Form.Item>
                <Form.Item label="学院" name="college">
                  <Input placeholder="例如 计算机工程学院" maxLength={80} />
                </Form.Item>
                <Button type="primary" htmlType="submit" loading={create.isPending} block>
                  创建账号
                </Button>
              </Form>
            </Card>

            <Card title="内容下架" size="small">
              <Typography.Paragraph type="secondary" style={{ marginBottom: 12 }}>
                管理员进入问题详情页后，会看到“删除问题”和回答旁的“下架”按钮；
                下架后普通用户不再可见。
              </Typography.Paragraph>
              <Button onClick={() => navigate('/questions')}>打开问题列表</Button>
            </Card>
          </Space>
        </Col>
      </Row>
    </Space>
  );
}

import { useState } from 'react';
import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { Link, useNavigate } from 'react-router-dom';
import { register } from '@/features/auth/api/authApi';
import { useAuthStore } from '@/features/auth/state/authStore';
import { APP_NAME } from '@/shared/lib/app';

interface RegisterForm {
  username: string;
  displayName: string;
  email: string;
  password: string;
  college?: string;
  className?: string;
}

export function RegisterPage() {
  const navigate = useNavigate();
  const login = useAuthStore((state) => state.login);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const onFinish = async (values: RegisterForm) => {
    setSubmitting(true);
    setError(null);
    try {
      await register(values);
      await login({ username: values.username, password: values.password });
      navigate('/questions', { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : '注册失败，请重试');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', background: '#f5f7fa' }}>
      <Card style={{ width: 460 }}>
        <Typography.Title level={3} style={{ textAlign: 'center', marginBottom: 4 }}>
          注册 {APP_NAME}
        </Typography.Title>
        <Typography.Paragraph type="secondary" style={{ textAlign: 'center' }}>
          使用学号即可注册，注册后自动登录
        </Typography.Paragraph>
        {error ? <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} /> : null}
        <Form<RegisterForm> layout="vertical" onFinish={onFinish} requiredMark={false}>
          <Form.Item
            label="学号 / 工号"
            name="username"
            rules={[
              { required: true, message: '请输入学号或工号' },
              { pattern: /^[A-Za-z0-9]{4,20}$/, message: '4~20 位字母或数字' },
            ]}
          >
            <Input placeholder="例如 2023004" autoComplete="username" />
          </Form.Item>
          <Form.Item
            label="昵称"
            name="displayName"
            rules={[{ required: true, message: '请输入昵称' }, { max: 20, message: '最多 20 个字符' }]}
          >
            <Input placeholder="显示在问题列表里的名字" />
          </Form.Item>
          <Form.Item
            label="邮箱"
            name="email"
            rules={[
              { required: true, message: '请输入邮箱' },
              { type: 'email', message: '邮箱格式不正确' },
            ]}
          >
            <Input placeholder="you@campus.edu.cn" autoComplete="email" />
          </Form.Item>
          <Form.Item
            label="密码"
            name="password"
            rules={[
              { required: true, message: '请输入密码' },
              { min: 8, max: 64, message: '密码长度 8~64 位' },
            ]}
          >
            <Input.Password placeholder="至少 8 位" autoComplete="new-password" />
          </Form.Item>
          <Form.Item label="学院" name="college">
            <Input placeholder="例如 计算机工程学院" />
          </Form.Item>
          <Form.Item label="班级" name="className">
            <Input placeholder="例如 计科2301" />
          </Form.Item>
          <Form.Item style={{ marginBottom: 8 }}>
            <Button type="primary" htmlType="submit" block loading={submitting}>
              注册并登录
            </Button>
          </Form.Item>
        </Form>
        <div style={{ textAlign: 'center' }}>
          <Typography.Text type="secondary">已有账号？</Typography.Text>
          <Link to="/login">去登录</Link>
        </div>
      </Card>
    </div>
  );
}

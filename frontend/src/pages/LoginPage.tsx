import { useState } from 'react';
import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/state/authStore';
import { APP_NAME } from '@/shared/lib/app';

interface LoginForm {
  username: string;
  password: string;
}

function resolveFrom(search: string, state: unknown): string {
  const params = new URLSearchParams(search);
  const queryFrom = params.get('from');
  if (queryFrom) return queryFrom;
  const stateFrom = (state as { from?: string } | null)?.from;
  return stateFrom ?? '/questions';
}

export function LoginPage() {
  const navigate = useNavigate();
<<<<<<< HEAD
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [form, setForm] = useState({
    username: '',
    password: '',
    displayName: '',
    email: '',
    college: '',
    className: '',
  });
  const [error, setError] = useState('');
  const set = (k: keyof typeof form) => (e: { target: { value: string } }) =>
    setForm({ ...form, [k]: e.target.value });
=======
  const location = useLocation();
  const status = useAuthStore((state) => state.status);
  const login = useAuthStore((state) => state.login);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const from = resolveFrom(location.search, location.state);
>>>>>>> develop

  if (status === 'authenticated') {
    return <Navigate to={from} replace />;
  }

  const onFinish = async (values: LoginForm) => {
    setSubmitting(true);
    setError(null);
    try {
      await login(values);
      navigate(from, { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : '登录失败，请重试');
    } finally {
      setSubmitting(false);
    }
  };

  return (
<<<<<<< HEAD
    <div className="form-page narrow">
      <div className="tabs">
        <button className={mode === 'login' ? 'active' : ''} onClick={() => setMode('login')}>
          登录
        </button>
        <button className={mode === 'register' ? 'active' : ''} onClick={() => setMode('register')}>
          注册
        </button>
      </div>
      <label>
        学号 / 工号
        <input value={form.username} onChange={set('username')} />
      </label>
      <label>
        密码
        <input type="password" value={form.password} onChange={set('password')} />
      </label>
      {mode === 'register' && (
        <>
          <label>
            昵称
            <input value={form.displayName} onChange={set('displayName')} />
          </label>
          <label>
            校园邮箱
            <input value={form.email} onChange={set('email')} />
          </label>
          <label>
            学院
            <input value={form.college} onChange={set('college')} />
          </label>
          <label>
            班级
            <input value={form.className} onChange={set('className')} />
          </label>
        </>
      )}
      {error && <p className="error">{error}</p>}
      <button className="primary" onClick={submit}>
        {mode === 'login' ? '登录' : '注册并登录'}
      </button>
=======
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', background: '#f5f7fa' }}>
      <Card style={{ width: 380 }}>
        <Typography.Title level={3} style={{ textAlign: 'center', marginBottom: 4 }}>
          {APP_NAME}
        </Typography.Title>
        <Typography.Paragraph type="secondary" style={{ textAlign: 'center' }}>
          登录后即可提问、评论与接收通知
        </Typography.Paragraph>
        {error ? <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} /> : null}
        <Form<LoginForm> layout="vertical" onFinish={onFinish} requiredMark={false}>
          <Form.Item
            label="学号 / 工号"
            name="username"
            rules={[{ required: true, message: '请输入学号或工号' }]}
          >
            <Input placeholder="例如 2023001" autoComplete="username" />
          </Form.Item>
          <Form.Item
            label="密码"
            name="password"
            rules={[{ required: true, message: '请输入密码' }]}
          >
            <Input.Password placeholder="请输入密码" autoComplete="current-password" />
          </Form.Item>
          <Form.Item style={{ marginBottom: 8 }}>
            <Button type="primary" htmlType="submit" block loading={submitting}>
              登录
            </Button>
          </Form.Item>
        </Form>
        <div style={{ textAlign: 'center' }}>
          <Typography.Text type="secondary">还没有账号？</Typography.Text>
          <Link to="/register">去注册</Link>
        </div>
      </Card>
>>>>>>> develop
    </div>
  );
}

import { Card, Empty, List, Space, Tag, Typography } from 'antd';
import { Link } from 'react-router-dom';
import { useRelatedQuestions } from '../hooks/useRelatedQuestions';

export interface RelatedQuestionsCardProps {
  questionId: number;
}

export function RelatedQuestionsCard({ questionId }: RelatedQuestionsCardProps) {
  const relatedQuery = useRelatedQuestions(questionId, 5);
  const items = relatedQuery.data ?? [];

  return (
    <Card title="相关问题" size="small" loading={relatedQuery.isPending}>
      {items.length === 0 ? (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无相关问题" />
      ) : (
        <List
          dataSource={items}
          renderItem={(item) => (
            <List.Item key={item.id} style={{ paddingInline: 0 }}>
              <Space direction="vertical" size={2} style={{ width: '100%' }}>
                <Link to={`/questions/${item.id}`}>
                  <Typography.Text>{item.title}</Typography.Text>
                </Link>
                <Space size={8} wrap>
                  <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                    {item.answerCount} 个回答
                  </Typography.Text>
                  {item.accepted ? (
                    <Tag color="green" style={{ marginInlineEnd: 0, fontSize: 11 }}>
                      已采纳
                    </Tag>
                  ) : null}
                  <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                    相似度 {Math.round(item.similarity * 100)}%
                  </Typography.Text>
                </Space>
              </Space>
            </List.Item>
          )}
        />
      )}
    </Card>
  );
}

import { useState } from 'react';
import { Alert, Button, Checkbox, Input, Select, Space, Table, Tag, Typography } from 'antd';
import type { TableProps } from 'antd';
import { Link } from 'react-router-dom';
import { TagList } from '@/features/question/components/TagList';
import { usePopularTags } from '@/features/question/hooks/usePopularTags';
import {
  SEARCH_PAGE_SIZE,
  type SearchResultItem,
  type SearchSort,
} from '@/features/search/api/searchApi';
import { useSearchQuestions } from '@/features/search/hooks/useSearchQuestions';
import { formatDateTime } from '@/shared/lib/datetime';

const SORT_OPTIONS: { value: SearchSort; label: string }[] = [
  { value: 'relevance', label: '相关度' },
  { value: 'newest', label: '最新' },
  { value: 'active', label: '最近活跃' },
  { value: 'hot', label: '得分最高' },
];

export function SearchPage() {
  const [keywordInput, setKeywordInput] = useState('');
  const [keyword, setKeyword] = useState('');
  const [sort, setSort] = useState<SearchSort>('relevance');
  const [tag, setTag] = useState<string | undefined>(undefined);
  const [unanswered, setUnanswered] = useState(false);
  const [bounty, setBounty] = useState(false);
  const [page, setPage] = useState(1);

  const searchQuery = useSearchQuestions({
    q: keyword,
    tag,
    sort,
    unanswered,
    bounty,
    page,
    size: SEARCH_PAGE_SIZE,
  });
  const tagsQuery = usePopularTags();

  const selectTag = (next: string) => {
    setTag(next);
    setPage(1);
  };

  const resetFilters = () => {
    setKeywordInput('');
    setKeyword('');
    setSort('relevance');
    setTag(undefined);
    setUnanswered(false);
    setBounty(false);
    setPage(1);
  };

  const columns: TableProps<SearchResultItem>['columns'] = [
    {
      title: '问题',
      key: 'title',
      render: (_value, record) => (
        <Space direction="vertical" size={2}>
          <Link to={`/questions/${record.id}`}>
            <Typography.Text strong>{record.title}</Typography.Text>
          </Link>
          <Typography.Text type="secondary">{record.excerpt}</Typography.Text>
        </Space>
      ),
    },
    {
      title: '标签',
      key: 'tags',
      width: 200,
      render: (_value, record) => (
        <TagList tags={record.tags} activeTag={tag} onSelect={selectTag} />
      ),
    },
    {
      title: '作者',
      key: 'author',
      width: 110,
      render: (_value, record) => record.author.displayName,
    },
    {
      title: '回答',
      key: 'answerCount',
      width: 100,
      render: (_value, record) =>
        record.accepted ? (
          <Typography.Text type="success">{record.answerCount} · 已采纳</Typography.Text>
        ) : (
          <Typography.Text>{record.answerCount}</Typography.Text>
        ),
    },
    {
      title: '得分',
      dataIndex: 'score',
      key: 'score',
      width: 80,
    },
    {
      title: '悬赏',
      key: 'bounty',
      width: 90,
      render: (_value, record) =>
        record.bountyOpen ? <Tag color="volcano">悬赏中</Tag> : <Typography.Text type="secondary">—</Typography.Text>,
    },
    {
      title: '发布时间',
      key: 'createdAt',
      width: 165,
      render: (_value, record) => formatDateTime(record.createdAt),
    },
  ];

  const tagOptions = (tagsQuery.data ?? []).map((item) => ({
    value: item.name,
    label: `${item.name}（${item.questionCount}）`,
  }));

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        搜索问题
      </Typography.Title>

      <Space wrap size={12}>
        <Input.Search
          allowClear
          placeholder="关键词（标题、正文或标签）"
          style={{ width: 320 }}
          value={keywordInput}
          onChange={(event) => setKeywordInput(event.target.value)}
          onSearch={(value) => {
            setKeyword(value.trim());
            setPage(1);
          }}
        />
        <Select
          allowClear
          placeholder="按标签筛选"
          style={{ width: 180 }}
          loading={tagsQuery.isPending}
          options={tagOptions}
          value={tag}
          onChange={(value) => {
            setTag(value);
            setPage(1);
          }}
        />
        <Select<SearchSort>
          style={{ width: 140 }}
          options={SORT_OPTIONS}
          value={sort}
          onChange={(value) => {
            setSort(value);
            setPage(1);
          }}
        />
        <Checkbox
          checked={unanswered}
          onChange={(event) => {
            setUnanswered(event.target.checked);
            setPage(1);
          }}
        >
          只看未回答
        </Checkbox>
        <Checkbox
          checked={bounty}
          onChange={(event) => {
            setBounty(event.target.checked);
            setPage(1);
          }}
        >
          只看悬赏
        </Checkbox>
        <Button onClick={resetFilters}>重置</Button>
      </Space>

      {searchQuery.isError ? (
        <Alert
          type="error"
          showIcon
          message="搜索失败"
          description={searchQuery.error?.message ?? '请稍后重试'}
        />
      ) : null}

      <Table<SearchResultItem>
        rowKey="id"
        columns={columns}
        dataSource={searchQuery.data?.items ?? []}
        loading={searchQuery.isFetching}
        scroll={{ x: 1000 }}
        locale={{ emptyText: '没有匹配的问题，换个关键词或放宽筛选条件。' }}
        pagination={{
          current: page,
          pageSize: SEARCH_PAGE_SIZE,
          total: searchQuery.data?.total ?? 0,
          showSizeChanger: false,
          showTotal: (total) => `共 ${total} 条结果`,
          onChange: setPage,
        }}
      />
    </Space>
  );
}

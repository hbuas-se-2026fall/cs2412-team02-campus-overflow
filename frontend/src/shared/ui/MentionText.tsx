import type { ReactNode } from 'react';

const MENTION_PATTERN = /@[\p{L}\p{N}_-]{1,20}/gu;

export interface MentionTextProps {
  text: string;
}

export function MentionText({ text }: MentionTextProps) {
  const parts: ReactNode[] = [];
  let cursor = 0;

  for (const match of text.matchAll(MENTION_PATTERN)) {
    const token = match[0];
    const index = match.index;
    if (token === undefined || index === undefined) {
      continue;
    }
    if (index > cursor) {
      parts.push(text.slice(cursor, index));
    }
    parts.push(
      <span
        key={`${index}-${token}`}
        style={{
          color: '#1677ff',
          backgroundColor: '#e6f4ff',
          borderRadius: 4,
          padding: '0 4px',
        }}
      >
        {token}
      </span>,
    );
    cursor = index + token.length;
  }

  if (cursor < text.length) {
    parts.push(text.slice(cursor));
  }

  return <>{parts}</>;
}

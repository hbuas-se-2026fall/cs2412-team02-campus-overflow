import { useMutation, useQueryClient } from '@tanstack/react-query';
import {
  acceptAnswer,
  castVote,
  postComment,
  submitAnswer,
} from '../api/questionApi';
import { questionKeys } from './queryKeys';

export function useCastVote(questionId: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { targetType: 'QUESTION' | 'ANSWER'; targetId: number; value: number }) =>
      castVote(payload.targetType, payload.targetId, payload.value),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: questionKeys.detail(questionId) });
      void queryClient.invalidateQueries({ queryKey: questionKeys.lists() });
    },
  });
}

export function useSubmitAnswer(questionId: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: string) => submitAnswer(questionId, body),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: questionKeys.detail(questionId) });
      void queryClient.invalidateQueries({ queryKey: questionKeys.lists() });
    },
  });
}

export function useAcceptAnswer(questionId: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (answerId: number) => acceptAnswer(questionId, answerId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: questionKeys.detail(questionId) });
      void queryClient.invalidateQueries({ queryKey: questionKeys.lists() });
    },
  });
}

export function usePostComment(questionId: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { targetType: 'QUESTION' | 'ANSWER'; targetId: number; body: string }) =>
      postComment(payload.targetType, payload.targetId, payload.body, questionId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: questionKeys.detail(questionId) });
    },
  });
}

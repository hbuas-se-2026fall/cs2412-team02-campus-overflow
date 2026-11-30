package com.campusoverflow.bootstrap.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;

/**
 * 区分“可重试”和“永久失败”的投递异常。
 * <p>
 * 发件箱按 id 顺序投递，遇到失败会停止本批以保序。若把永久失败（例如事件类型不存在、
 * 订阅方仍是 walking-skeleton 的 {@link UnsupportedOperationException}）也当作可重试，
 * 该事件会以指数退避重试 10 次并阻塞其后的所有事件，形成“发件箱阻塞”。
 * 永久失败应立即进入死信并继续处理后续事件；瞬时失败（数据库连接、死锁等）仍然重试。
 */
public final class OutboxFailureClassifier {

    private OutboxFailureClassifier() {
    }

    public static boolean isPermanent(Throwable error) {
        Throwable cursor = error;
        while (cursor != null) {
            if (cursor instanceof UnsupportedOperationException
                    || cursor instanceof IllegalArgumentException
                    || cursor instanceof ClassNotFoundException
                    || cursor instanceof JsonProcessingException
                    || cursor instanceof LinkageError) {
                return true;
            }
            cursor = cursor.getCause();
        }
        return false;
    }
}
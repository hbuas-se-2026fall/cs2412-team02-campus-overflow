package com.campusoverflow.bootstrap.demo;

import com.campusoverflow.identity.api.IdentityApi;
import com.campusoverflow.identity.application.AdminUserService;
import com.campusoverflow.identity.application.CourseService;
import com.campusoverflow.identity.application.CreateCourseCommand;
import com.campusoverflow.identity.application.CreateStaffCommand;
import com.campusoverflow.identity.application.RegisterUserCommand;
import com.campusoverflow.identity.application.UserRegistrationService;
import com.campusoverflow.identity.domain.CourseRole;
import com.campusoverflow.qa.application.command.AnswerCommandService;
import com.campusoverflow.qa.application.command.CommentService;
import com.campusoverflow.qa.application.command.PostCommentCommand;
import com.campusoverflow.qa.application.command.PostQuestionCommand;
import com.campusoverflow.qa.application.command.QuestionCommandService;
import com.campusoverflow.qa.application.command.VoteService;
import com.campusoverflow.qa.domain.TargetType;
import com.campusoverflow.reputation.application.BountyService;
import com.campusoverflow.shared.security.Actor;
import com.campusoverflow.shared.security.Role;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 演示数据（仅 demo profile 生效）：一门课、6 个账号、3 个问题，覆盖提问→回答→投票→认证→采纳→评论→悬赏全链路。
 * 课堂演示与验收时可直接登录查看效果；所有账号密码取自配置项 {@code co.demo.password}。
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final IdentityApi identity;
    private final UserRegistrationService registration;
    private final AdminUserService admins;
    private final CourseService courses;
    private final QuestionCommandService questions;
    private final AnswerCommandService answers;
    private final VoteService votes;
    private final CommentService comments;
    private final BountyService bounties;
    private final String demoPassword;

    public DemoDataSeeder(IdentityApi identity, UserRegistrationService registration, AdminUserService admins,
                          CourseService courses, QuestionCommandService questions, AnswerCommandService answers,
                          VoteService votes, CommentService comments, BountyService bounties,
                          @Value("${co.demo.password}") String demoPassword) {
        this.identity = identity;
        this.registration = registration;
        this.admins = admins;
        this.courses = courses;
        this.questions = questions;
        this.answers = answers;
        this.votes = votes;
        this.comments = comments;
        this.bounties = bounties;
        this.demoPassword = demoPassword;
    }

    /** 演示题库条目：作者、标题、正文、标签。 */
    private record DemoQuestion(Actor author, String title, String body, List<String> tags) {
    }

    @Override
    public void run(ApplicationArguments args) {
        if (identity.findByDisplayName("系统管理员").isPresent()) {
            LOG.info("演示数据已存在，跳过初始化");
            return;
        }
        Actor system = new Actor(0L, "system", Role.ADMIN); // 引导用虚拟主体，仅用于创建第一个管理员

        long adminId = admins.createStaff(system, new CreateStaffCommand("admin01", "系统管理员",
                "admin@campus.edu.cn", demoPassword, Role.ADMIN, "信息中心"));
        Actor admin = new Actor(adminId, "系统管理员", Role.ADMIN);

        long teacherId = admins.createStaff(admin, new CreateStaffCommand("T2001", "王老师", "wang@campus.edu.cn",
                demoPassword, Role.TEACHER, "计算机工程学院"));
        long taId = admins.createStaff(admin, new CreateStaffCommand("TA3001", "李助教", "li@campus.edu.cn",
                demoPassword, Role.TA, "计算机工程学院"));
        Actor teacher = new Actor(teacherId, "王老师", Role.TEACHER);
        Actor ta = new Actor(taId, "李助教", Role.TA);

        long mingId = registration.register(new RegisterUserCommand("2023001", "小明", "ming@campus.edu.cn",
                demoPassword, "计算机工程学院", "计科2301"));
        long hongId = registration.register(new RegisterUserCommand("2023002", "小红", "hong@campus.edu.cn",
                demoPassword, "计算机工程学院", "计科2301"));
        long gangId = registration.register(new RegisterUserCommand("2023003", "小刚", "gang@campus.edu.cn",
                demoPassword, "计算机工程学院", "计科2302"));
        Actor ming = new Actor(mingId, "小明", Role.STUDENT);
        Actor hong = new Actor(hongId, "小红", Role.STUDENT);
        Actor gang = new Actor(gangId, "小刚", Role.STUDENT);
        List.of(mingId, hongId, gangId).forEach(id -> admins.verify(admin, id));

        long courseId = courses.create(teacher, new CreateCourseCommand("CS2001", "数据结构", "2026-秋"));
        courses.join(ta, courseId);
        courses.assignRole(teacher, courseId, taId, CourseRole.TA);
        List.of(ming, hong, gang).forEach(s -> courses.join(s, courseId));

        long q1 = questions.post(ming, new PostQuestionCommand(courseId, "红黑树插入新节点后为什么必须旋转？",
                """
                课上讲到红黑树插入后要做变色和旋转，我理解变色是为了维持 “红节点不能相邻”，
                但是为什么某些情况下仅靠变色不够、一定要旋转？有没有一个直观的解释方式？
                java
                void insertFixup(Node z) { /* ... */ }
                """, List.of("数据结构", "红黑树")));

        long a1 = answers.submit(hong, q1, """
                关键在于黑高这个不变量：变色只能在局部交换红黑属性，不能改变某条路径上的黑节点个数分布；
                当 “父节点与叔节点” 颜色不同（叔节点为黑）时，单纯变色会破坏黑高平衡，只能通过旋转把子树结构改成
                可以合法变色的形态。可以这样记：叔红变色、叔黑旋转。
                """);
        answers.submit(teacher, q1, """
                补充一个动手的办法：用 5、3、7、1、2 这个序列手工插入一遍，
                在每一步画出树并标注黑高，你会看到第 5 个元素插入时不旋转必然出现两个相邻红节点。
                """);

        votes.cast(gang, TargetType.ANSWER, a1, 1);
        votes.cast(ming, TargetType.ANSWER, a1, 1);
        votes.cast(gang, TargetType.QUESTION, q1, 1);
        answers.endorse(teacher, a1);
        answers.accept(ming, q1, a1);
        comments.post(gang, new PostCommentCommand(TargetType.ANSWER, a1, null, "@小红 “叔红变色、叔黑旋转” 这个口诀太好记了，谢谢！"));

        long q2 = questions.post(gang, new PostQuestionCommand(courseId,
                "Spring Boot 中 @Transactional 为什么在同类方法调用时会失效？",
                """
                我在 Service 里写了 public void a() { b(); }，其中 b() 上标了 @Transactional，
                但是抛异常后数据并没有回滚。换成从另一个 Bean 调用 b() 就正常了，这是为什么？
                """, List.of("java", "spring-boot", "事务")));
        bounties.open(teacher, q2, 50, 7);

        questions.post(hong, new PostQuestionCommand(courseId, "MySQL 的 ngram 全文索引是如何支持中文检索的？",
                """
                默认的全文索引按空格分词，对中文几乎无效。课程项目里用到了 WITH PARSER ngram，
                想知道它的分词粒度 ngram_token_size 如何影响检索效果和索引体积？
                """, List.of("mysql", "全文检索")));

        // 答辩要求演示数据不少于 20 个问题、5 个标签；上面 3 个是精编问题，这里再补充 17 个常见技术问题。
        List<DemoQuestion> moreQuestions = List.of(
                new DemoQuestion(ming, "为什么 MySQL 的联合索引要遵循最左前缀原则？",
                        "建了 (a, b) 联合索引后，只按 b 查询却用不上索引。联合索引在 B+ 树里先按 a 再按 b 排序，"
                                + "跳过 a 就定位不到有序区间，只能全表扫描。", List.of("mysql", "索引")),
                new DemoQuestion(hong, "RR 隔离级别下幻读到底能不能完全避免？",
                        "InnoDB 的 RR 用 MVCC 解决快照读的幻读，但当前读（SELECT ... FOR UPDATE）仍要靠间隙锁。"
                                + "范围条件写不好时依然会看到新插入的行。", List.of("数据库", "事务")),
                new DemoQuestion(gang, "为什么给字符串字段建索引时建议使用前缀索引？",
                        "邮箱、URL 这类长字符串整列建索引很占空间，前缀索引只取前 N 个字符，"
                                + "在区分度足够的前提下能显著降低索引体积。", List.of("mysql", "索引")),
                new DemoQuestion(teacher, "缓存穿透、缓存击穿和缓存雪崩分别怎么处理？",
                        "穿透是查不存在的数据，用空值缓存或布隆过滤器；击穿是热点 key 失效，用互斥重建；"
                                + "雪崩是大量 key 同时过期，给 TTL 加随机抖动并做多级缓存。", List.of("redis", "缓存")),
                new DemoQuestion(ming, "Redis 的 ZSET 如何实现排行榜的同分排名？",
                        "ZSET 默认按 score 升序、score 相同按 member 字典序，同分时排名会受 member 影响；"
                                + "常见做法是把时间戳拼进 member，保证同分也能稳定排序。", List.of("redis", "缓存")),
                new DemoQuestion(hong, "HashMap 在 JDK 8 里为什么改成红黑树？",
                        "链表过长时查询退化成 O(n)，JDK 8 在链表长度达到 8 且桶容量足够时转红黑树，"
                                + "把最坏查找复杂度降到 O(log n)。", List.of("java", "数据结构")),
                new DemoQuestion(gang, "线程池的 corePoolSize 和 maximumPoolSize 应该怎么配？",
                        "CPU 密集型任务线程数接近核数，IO 密集型可以适当放大；"
                                + "还要结合队列容量一起看，队列过大时 maximumPoolSize 实际上不会生效。", List.of("java", "并发")),
                new DemoQuestion(teacher, "@Transactional 的 REQUIRES_NEW 传播级别有什么坑？",
                        "REQUIRES_NEW 会挂起外层事务并新开一个事务，如果内层回滚、外层继续提交，"
                                + "很容易出现部分成功；同时它需要独立的数据库连接，连接池小时可能死锁。", List.of("spring-boot", "事务")),
                new DemoQuestion(ming, "Spring Boot 自动配置的原理是什么？",
                        "启动类上的 @EnableAutoConfiguration 通过 AutoConfigurationImportSelector 读取 "
                                + "META-INF/spring/...AutoConfiguration.imports，再按 @Conditional 条件决定是否装配。", List.of("spring-boot", "java")),
                new DemoQuestion(hong, "快速排序在什么情况下会退化成 O(n²)？",
                        "每次划分都极端不平衡时（例如已排序数组总选第一个元素做基准），递归深度变成 n；"
                                + "随机化基准或三数取中可以缓解。", List.of("算法", "数据结构")),
                new DemoQuestion(gang, "红黑树和 AVL 树在工程上应该怎么选？",
                        "AVL 更严格平衡、查询略快，但插入删除的旋转更多；红黑树平衡条件更松，"
                                + "写多读少的场景更合适，Java 的 TreeMap 和 HashMap 都选了红黑树。", List.of("数据结构", "红黑树")),
                new DemoQuestion(teacher, "HTTP 的 Keep-Alive 和 TCP 长连接是一回事吗？",
                        "不是。Keep-Alive 是 HTTP 层复用同一条 TCP 连接发多个请求，"
                                + "TCP 长连接则是传输层不主动断开；HTTP/1.1 默认开启 Keep-Alive。", List.of("网络", "http")),
                new DemoQuestion(ming, "为什么 HTTPS 同时需要非对称加密和对称加密？",
                        "握手阶段用非对称加密安全地协商出会话密钥，之后用对称加密传输数据；"
                                + "这样既解决了密钥分发，又避免了非对称加密的性能开销。", List.of("网络", "http")),
                new DemoQuestion(hong, "Docker 多阶段构建为什么能显著减小镜像体积？",
                        "builder 阶段下载依赖、编译打包，runtime 阶段只拷贝产物和运行时，"
                                + "源码、Maven 缓存和编译工具都不会进入最终镜像。", List.of("docker", "部署")),
                new DemoQuestion(gang, "Testcontainers 和内存数据库做集成测试有什么区别？",
                        "Testcontainers 启动真实 MySQL/Redis，能验证 Flyway、ngram 索引和 SQL 方言；"
                                + "H2 之类的内存库行为与生产差异大，容易把问题留到线上。", List.of("测试", "部署")),
                new DemoQuestion(teacher, "React 的 useEffect 依赖数组到底该怎么写？",
                        "依赖数组要包含 effect 里用到的所有响应式值；空数组只执行一次，"
                                + "漏写依赖会读到旧值，写多了又会导致重复执行。", List.of("前端", "react")),
                new DemoQuestion(ming, "TypeScript 的 unknown 和 any 应该怎么选？",
                        "any 会关闭类型检查，unknown 则要求先做类型收窄再使用；"
                                + "处理外部输入时优先用 unknown，把校验显式写出来。", List.of("前端", "typescript")));

        moreQuestions.forEach(q -> questions.post(q.author(),
                new PostQuestionCommand(courseId, q.title(), q.body(), q.tags())));

        LOG.info("演示数据初始化完成：管理员 admin01 / 教师 T2001 / 助教 TA3001 / 学生 2023001-2023003，"
                + "共 20 个问题，密码 {}", demoPassword);
    }
}

package cn.niter.forum;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 应用上下文加载测试（集成测试）。
 * <p>
 * 该测试会启动完整的 Spring 上下文，依赖可用的 MySQL 数据库以及百度/腾讯/极光等外部服务凭证，
 * 因此默认通过 {@link Disabled} 关闭，仅在具备完整集成环境时手动开启。
 * 单元测试请参见 {@code cn.niter.forum.api} 与 {@code cn.niter.forum.service} 包下的用例。
 */
@SpringBootTest
@Disabled("需要可用的 MySQL 数据库及外部服务凭证，仅用于集成测试环境")
class CommunityApplicationTests {

    @Test
    void contextLoads() {
    }

}

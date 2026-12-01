package vn.rikkei.cinemabox.common;

import jakarta.annotation.PreDestroy;
import java.lang.reflect.Method;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Cho IntelliJ kết nối tới đúng H2 in-memory của ứng dụng khi bật chế độ local.
 * H2 là runtimeOnly trong build.gradle, nên gọi API của nó bằng reflection.
 */
@Component
@ConditionalOnProperty(name = "cinemabox.h2.tcp.enabled", havingValue = "true")
public class LocalH2TcpServer implements ApplicationRunner {

    private Object server;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Class<?> serverClass = Class.forName("org.h2.tools.Server");
        Method create = serverClass.getMethod("createTcpServer", String[].class);
        server = create.invoke(null, (Object) new String[] {
                "-tcpPort", "9092", "-tcpDaemon", "-ifExists"
        });
        serverClass.getMethod("start").invoke(server);
    }

    @PreDestroy
    public void stop() throws Exception {
        if (server != null) {
            server.getClass().getMethod("stop").invoke(server);
        }
    }
}

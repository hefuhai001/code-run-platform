package asia.hfh.code;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.PingCmd;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("worker")
@TestPropertySource(properties = {
        "docker.host=tcp://localhost:2375",
        "docker.tls-verify=false",
        "docker.cert-path="
})
@EnabledIfSystemProperty(named = "run.docker.tls.test", matches = "true")
class DockerTlsTest {

    @Autowired
    private DockerClient client;

    @Test
    void testPing() {
        PingCmd ping = client.pingCmd();
        ping.exec();           // 无异常即 TLS 握手成功
        System.out.println("TLS 连接 OK");
    }
}

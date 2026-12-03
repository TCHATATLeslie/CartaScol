package com.cartascol.generation.support;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;

import java.time.Duration;

/** Stockage S3 de test : la même image SeaweedFS que dans deploy/docker-compose.yml. */
public class SeaweedFsContainer extends GenericContainer<SeaweedFsContainer> {

    public static final String UTILISATEUR = "cartascol";
    public static final String MOT_DE_PASSE = "cartascol123";

    private static final String CONFIG_S3 = """
            {"identities":[{"name":"cartascol","credentials":[{"accessKey":"cartascol","secretKey":"cartascol123"}],
            "actions":["Admin","Read","Write","List","Tagging"]}]}
            """;

    public SeaweedFsContainer() {
        super("chrislusf/seaweedfs:4.54");
        withCommand("server", "-dir=/data", "-s3", "-s3.port=9000", "-s3.config=/etc/seaweedfs/s3.json");
        withCopyToContainer(Transferable.of(CONFIG_S3), "/etc/seaweedfs/s3.json");
        withExposedPorts(9000);
        waitingFor(Wait.forHttp("/").forPort(9000).forStatusCodeMatching(code -> code < 500)
                .withStartupTimeout(Duration.ofMinutes(2)));
    }

    public String url() {
        return "http://" + getHost() + ":" + getMappedPort(9000);
    }
}

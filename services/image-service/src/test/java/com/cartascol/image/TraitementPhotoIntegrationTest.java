package com.cartascol.image;

import com.cartascol.image.support.SeaweedFsContainer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Parcours complet : envoi d'une photo → stockage S3 → file RabbitMQ → recadrage → photo.chargee et photo.traitee.
 * PostgreSQL, Kafka, RabbitMQ et SeaweedFS tournent dans Docker (Testcontainers).
 */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer",
        "spring.kafka.producer.properties.spring.json.add.type.headers=false",
        "minio.bucket-brutes=photos-brutes",
        "minio.bucket-traitees=photos-traitees"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class TraitementPhotoIntegrationTest {

    private static final String BASE = "/api/image/v1";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.8.0");

    @Container
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13-management");

    @Container
    static final SeaweedFsContainer S3 = new SeaweedFsContainer();

    @DynamicPropertySource
    static void proprietes(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);
        registry.add("minio.url", S3::url);
        registry.add("minio.access-key", () -> SeaweedFsContainer.UTILISATEUR);
        registry.add("minio.secret-key", () -> SeaweedFsContainer.MOT_DE_PASSE);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockBean JwtDecoder jwtDecoder;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static byte[] photoPaysageJpeg() throws Exception {
        BufferedImage image = new BufferedImage(1600, 1200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.LIGHT_GRAY);
        g.fillRect(0, 0, 1600, 1200);
        g.setColor(Color.DARK_GRAY);
        g.fillOval(600, 300, 400, 500);
        g.dispose();
        var sortie = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", sortie);
        return sortie.toByteArray();
    }

    @Test
    void unePhotoEnvoyeeEstRecadreeEtSignalee() throws Exception {
        UUID eleve = UUID.randomUUID();
        UUID etab = UUID.randomUUID();
        var fichier = new MockMultipartFile("fichier", "photo.jpg", "image/jpeg", photoPaysageJpeg());

        String reponse = mvc.perform(multipart(BASE + "/photos").file(fichier).with(role("PHOTOGRAPHE"))
                        .param("eleveId", eleve.toString()).param("etablissementId", etab.toString()))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.statut").value("RECU"))
                .andReturn().getResponse().getContentAsString();
        String imageId = json.readTree(reponse).get("id").asText();

        // Le traitement se fait en arrière-plan via RabbitMQ
        JsonNode image = attendreFinDuTraitement(imageId);
        assertThat(image.get("statut").asText()).isEqualTo("TRAITE");
        assertThat(image.get("scoreQualite").asDouble()).isBetween(0.0, 1.0);

        byte[] png = mvc.perform(get(BASE + "/images/" + imageId + "/traitee").with(role("OPERATEUR")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage traitee = ImageIO.read(new ByteArrayInputStream(png));
        assertThat(traitee.getWidth()).isEqualTo(600);
        assertThat(traitee.getHeight()).isEqualTo(800);

        mvc.perform(get(BASE + "/images/" + imageId + "/brute").with(role("OPERATEUR")))
                .andExpect(status().isOk());

        List<JsonNode> chargees = lireMessages("photo.chargee", 1);
        assertThat(chargees.get(0).get("payload").get("imageId").asText()).isEqualTo(imageId);
        List<JsonNode> traitees = lireMessages("photo.traitee", 1);
        assertThat(traitees.get(0).get("payload").get("succes").asBoolean()).isTrue();
        assertThat(traitees.get(0).get("payload").get("eleveId").asText()).isEqualTo(eleve.toString());
    }

    @Test
    void unFichierQuiNEstPasUnePhotoEstRefuse() throws Exception {
        var texte = new MockMultipartFile("fichier", "photo.jpg", "image/jpeg", "pas une image".getBytes());

        mvc.perform(multipart(BASE + "/photos").file(texte).with(role("PHOTOGRAPHE"))
                        .param("eleveId", UUID.randomUUID().toString())
                        .param("etablissementId", UUID.randomUUID().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("fichier"));
    }

    private JsonNode attendreFinDuTraitement(String imageId) throws Exception {
        long fin = System.currentTimeMillis() + 30_000;
        JsonNode image = null;
        while (System.currentTimeMillis() < fin) {
            String corps = mvc.perform(get(BASE + "/images/" + imageId).with(role("OPERATEUR")))
                    .andReturn().getResponse().getContentAsString();
            image = json.readTree(corps);
            String statut = image.get("statut").asText();
            if (statut.equals("TRAITE") || statut.equals("ECHEC")) {
                return image;
            }
            Thread.sleep(300);
        }
        throw new AssertionError("traitement non terminé après 30 s : " + image);
    }

    private List<JsonNode> lireMessages(String topic, int attendus) throws Exception {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + System.nanoTime(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(topic));
            List<JsonNode> recus = new ArrayList<>();
            long fin = System.currentTimeMillis() + 15_000;
            while (recus.size() < attendus && System.currentTimeMillis() < fin) {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    recus.add(json.readTree(r.value()));
                }
            }
            assertThat(recus).as("messages reçus sur " + topic).hasSizeGreaterThanOrEqualTo(attendus);
            return recus;
        }
    }
}

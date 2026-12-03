package com.cartascol.generation;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoValidee;
import com.cartascol.events.Topics;
import com.cartascol.generation.support.SeaweedFsContainer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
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
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Parcours complet : élèves importés et photos validées (Kafka) → demande de lot → file RabbitMQ
 * → cartes dessinées → PDF dans le stockage S3 → lot.genere.
 */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer",
        "spring.kafka.producer.properties.spring.json.add.type.headers=false",
        "minio.bucket-cartes=cartes",
        "minio.bucket-photos=photos-traitees"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class GenerationLotIntegrationTest {

    private static final String BASE = "/api/generation/v1";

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
    @Autowired KafkaTemplate<String, Object> kafka;
    @Autowired MinioClient minio;
    @MockBean JwtDecoder jwtDecoder;

    private static RequestPostProcessor role(String role) {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private void deposerPhoto(UUID etab, UUID eleve, UUID image) throws Exception {
        if (!minio.bucketExists(BucketExistsArgs.builder().bucket("photos-traitees").build())) {
            minio.makeBucket(MakeBucketArgs.builder().bucket("photos-traitees").build());
        }
        BufferedImage photo = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        var g = photo.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, 600, 800);
        g.dispose();
        var png = new ByteArrayOutputStream();
        ImageIO.write(photo, "png", png);
        byte[] octets = png.toByteArray();
        minio.putObject(PutObjectArgs.builder().bucket("photos-traitees").object(etab + "/" + eleve + "/" + image + ".png")
                .stream(new ByteArrayInputStream(octets), octets.length, -1).contentType("image/png").build());
    }

    @Test
    void genereLePdfDesCartesDUneClasse() throws Exception {
        UUID etab = UUID.randomUUID();
        UUID classe = UUID.randomUUID();
        UUID jean = UUID.randomUUID();
        UUID awa = UUID.randomUUID();
        UUID paulSansPhoto = UUID.randomUUID();

        // 1. Les élèves importés, puis deux photos validées (image-service les a déjà rangées dans S3)
        kafka.send(Topics.ELEVES_IMPORTES, etab.toString(), Evenement.nouveau(Topics.ELEVES_IMPORTES, null,
                new ElevesImportes(UUID.randomUUID(), etab, List.of(
                        new ElevesImportes.EleveImporte(jean, classe, "M1", "Fokou", "Jean"),
                        new ElevesImportes.EleveImporte(awa, classe, "M2", "Ngo", "Awa"),
                        new ElevesImportes.EleveImporte(paulSansPhoto, classe, "M3", "Abena", "Paul")))));
        for (UUID eleve : List.of(jean, awa)) {
            UUID image = UUID.randomUUID();
            deposerPhoto(etab, eleve, image);
            kafka.send(Topics.PHOTO_VALIDEE, eleve.toString(), Evenement.nouveau(Topics.PHOTO_VALIDEE, null,
                    new PhotoValidee(eleve, image, etab, classe, UUID.randomUUID())));
        }

        // 2. Le gestionnaire demande le lot (on réessaie le temps que Kafka soit lu)
        String corps = "{\"etablissementId\":\"" + etab + "\",\"nomEtablissement\":\"Lycée de Douala\",\"classeIds\":[\""
                + classe + "\"],\"anneeScolaire\":\"2026-2027\",\"format\":\"PDF\"}";
        String reponse = null;
        long fin = System.currentTimeMillis() + 30_000;
        while (reponse == null && System.currentTimeMillis() < fin) {
            var r = mvc.perform(post(BASE + "/lots").with(role("GESTIONNAIRE"))
                    .contentType(MediaType.APPLICATION_JSON).content(corps)).andReturn().getResponse();
            if (r.getStatus() == 202 && json.readTree(r.getContentAsString()).get("nbCartes").asInt() == 2) {
                reponse = r.getContentAsString();
            } else {
                Thread.sleep(500);
            }
        }
        assertThat(reponse).as("lot de 2 cartes accepté").isNotNull();
        String lotId = json.readTree(reponse).get("id").asText();

        // 3. Génération en arrière-plan
        JsonNode lot = attendreFinDuLot(lotId);
        assertThat(lot.get("statut").asText()).isEqualTo("GENERE");
        assertThat(lot.get("pourcentage").asInt()).isEqualTo(100);

        byte[] pdf = mvc.perform(get(BASE + "/lots/" + lotId + "/fichier").with(role("IMPRIMEUR")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        PdfReader lecteur = new PdfReader(pdf);
        assertThat(lecteur.getNumberOfPages()).isEqualTo(2);
        lecteur.close();

        mvc.perform(get(BASE + "/lots").param("etablissementId", etab.toString()).with(role("IMPRIMEUR")))
                .andExpect(jsonPath("$[*].id", org.hamcrest.Matchers.hasItem(lotId)));

        // 4. lot.genere est parti pour impression-service
        //    (si la machine est lente, un premier lot d'une seule carte a pu être créé : on cherche le nôtre)
        JsonNode genere = lireLeMessageDuLot(Topics.LOT_GENERE, lotId);
        assertThat(genere.get("payload").get("lotId").asText()).isEqualTo(lotId);
        assertThat(genere.get("payload").get("nbCartes").asInt()).isEqualTo(2);
        assertThat(genere.get("payload").get("format").asText()).isEqualTo("PDF");
    }

    @Test
    void refuseUnLotPourUneClasseSansPhoto() throws Exception {
        mvc.perform(post(BASE + "/lots").with(role("GESTIONNAIRE")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etablissementId\":\"" + UUID.randomUUID() + "\",\"nomEtablissement\":\"L\","
                                + "\"classeIds\":[\"" + UUID.randomUUID() + "\"],\"anneeScolaire\":\"2026-2027\","
                                + "\"format\":\"PNG\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champ").value("classeIds"));
    }

    private JsonNode attendreFinDuLot(String lotId) throws Exception {
        long fin = System.currentTimeMillis() + 60_000;
        JsonNode lot = null;
        while (System.currentTimeMillis() < fin) {
            lot = json.readTree(mvc.perform(get(BASE + "/lots/" + lotId).with(role("GESTIONNAIRE")))
                    .andReturn().getResponse().getContentAsString());
            String statut = lot.get("statut").asText();
            if (statut.equals("GENERE") || statut.equals("ECHEC")) {
                return lot;
            }
            Thread.sleep(300);
        }
        throw new AssertionError("lot non terminé après 60 s : " + lot);
    }

    private JsonNode lireLeMessageDuLot(String topic, String lotId) throws Exception {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + System.nanoTime(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(topic));
            long fin = System.currentTimeMillis() + 15_000;
            while (System.currentTimeMillis() < fin) {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    JsonNode message = json.readTree(r.value());
                    if (message.get("payload").get("lotId").asText().equals(lotId)) {
                        return message;
                    }
                }
            }
            throw new AssertionError("aucun message " + topic + " pour le lot " + lotId);
        }
    }
}

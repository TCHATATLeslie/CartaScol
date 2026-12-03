package com.cartascol.shooting;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;
import com.cartascol.events.Topics;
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
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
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
 * Parcours complet d'une photo : élèves importés → séance → photo chargée → photo traitée → validation
 * → message photo.validee. PostgreSQL et Kafka tournent dans Docker (Testcontainers).
 */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer",
        "spring.kafka.producer.properties.spring.json.add.type.headers=false"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ParcoursPhotoIntegrationTest {

    private static final String BASE = "/api/shooting/v1";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.8.0");

    @DynamicPropertySource
    static void proprietes(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired KafkaTemplate<String, Object> kafka;
    @MockBean JwtDecoder jwtDecoder;

    private final UUID operateur = UUID.randomUUID();
    private final UUID photographe = UUID.randomUUID();

    private static RequestPostProcessor role(String role, UUID sub) {
        return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void unePhotoVaDeLImportJusquALaValidation() throws Exception {
        UUID etab = UUID.randomUUID();
        UUID classe = UUID.randomUUID();
        UUID jean = UUID.randomUUID();
        UUID awa = UUID.randomUUID();

        // 1. etablissement-service a importé deux élèves (le même événement arrive deux fois)
        var importes = Evenement.nouveau(Topics.ELEVES_IMPORTES, UUID.randomUUID(), new ElevesImportes(UUID.randomUUID(), etab,
                List.of(new ElevesImportes.EleveImporte(jean, classe, "M1", "Fokou", "Jean"),
                        new ElevesImportes.EleveImporte(awa, classe, "M2", "Ngo", "Awa"))));
        kafka.send(Topics.ELEVES_IMPORTES, etab.toString(), importes);
        kafka.send(Topics.ELEVES_IMPORTES, etab.toString(), importes);
        attendreAvancement(classe, "EN_ATTENTE", 2);

        // 2. le gestionnaire planifie la séance, le photographe la voit
        String seance = mvc.perform(post(BASE + "/seances").with(role("GESTIONNAIRE", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etablissementId\":\"" + etab + "\",\"classeId\":\"" + classe + "\",\"photographeId\":\""
                                + photographe + "\",\"datePrevue\":\"" + LocalDate.now().plusDays(1) + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String seanceId = json.readTree(seance).get("id").asText();
        mvc.perform(get(BASE + "/seances").with(role("PHOTOGRAPHE", photographe)))
                .andExpect(jsonPath("$[0].id").value(seanceId));
        mvc.perform(get(BASE + "/seances/" + seanceId + "/prises").with(role("PHOTOGRAPHE", photographe)))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nomEleve").value("Fokou Jean"));

        // 3. image-service a reçu puis traité la photo de Jean
        UUID image = UUID.randomUUID();
        kafka.send(Topics.PHOTO_CHARGEE, jean.toString(), Evenement.nouveau(Topics.PHOTO_CHARGEE, null,
                new PhotoChargee(image, jean, UUID.fromString(seanceId), "brutes/" + image + ".jpg")));
        kafka.send(Topics.PHOTO_TRAITEE, jean.toString(), Evenement.nouveau(Topics.PHOTO_TRAITEE, null,
                new PhotoTraitee(image, jean, true, "traitees/" + image + ".jpg", 0.93, null)));
        attendreAvancement(classe, "A_VALIDER", 1);

        // 4. l'opérateur valide la photo
        String file = mvc.perform(get(BASE + "/prises").param("classeId", classe.toString())
                        .with(role("OPERATEUR", operateur)))
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        String priseId = json.readTree(file).get(0).get("id").asText();

        mvc.perform(post(BASE + "/prises/" + priseId + "/validation").with(role("OPERATEUR", operateur))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VALIDER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("VALIDEE"));

        // Valider deux fois est refusé
        mvc.perform(post(BASE + "/prises/" + priseId + "/validation").with(role("OPERATEUR", operateur))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VALIDER\"}"))
                .andExpect(status().isConflict());

        mvc.perform(get(BASE + "/classes/" + classe + "/avancement").with(role("GESTIONNAIRE", UUID.randomUUID())))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.pourcentageValide").value(50));

        // 5. photo.validee est parti pour generation-service
        JsonNode valide = lireUnMessage(Topics.PHOTO_VALIDEE);
        assertThat(valide.get("type").asText()).isEqualTo("photo.validee");
        assertThat(valide.get("payload").get("eleveId").asText()).isEqualTo(jean.toString());
        assertThat(valide.get("payload").get("imageId").asText()).isEqualTo(image.toString());
        assertThat(valide.get("payload").get("etablissementId").asText()).isEqualTo(etab.toString());
        assertThat(valide.get("payload").get("validePar").asText()).isEqualTo(operateur.toString());
    }

    /** Les événements Kafka sont traités en arrière-plan : on interroge l'avancement jusqu'au résultat attendu. */
    private void attendreAvancement(UUID classe, String statut, int attendu) throws Exception {
        long fin = System.currentTimeMillis() + 30_000;
        int obtenu = -1;
        while (System.currentTimeMillis() < fin) {
            String reponse = mvc.perform(get(BASE + "/classes/" + classe + "/avancement")
                    .with(role("GESTIONNAIRE", UUID.randomUUID()))).andReturn().getResponse().getContentAsString();
            obtenu = json.readTree(reponse).get("parStatut").get(statut).asInt();
            if (obtenu == attendu) {
                return;
            }
            Thread.sleep(300);
        }
        assertThat(obtenu).as("nombre de photos " + statut).isEqualTo(attendu);
    }

    private JsonNode lireUnMessage(String topic) throws Exception {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + System.nanoTime(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(topic));
            List<ConsumerRecord<String, String>> recus = new ArrayList<>();
            long fin = System.currentTimeMillis() + 15_000;
            while (recus.isEmpty() && System.currentTimeMillis() < fin) {
                consumer.poll(Duration.ofMillis(500)).forEach(recus::add);
            }
            assertThat(recus).as("message reçu sur " + topic).isNotEmpty();
            return json.readTree(recus.get(0).value());
        }
    }
}

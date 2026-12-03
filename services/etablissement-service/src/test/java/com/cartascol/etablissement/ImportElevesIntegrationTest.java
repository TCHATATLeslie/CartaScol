package com.cartascol.etablissement;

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
import org.springframework.mock.web.MockMultipartFile;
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

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Parcours complet : créer un établissement, importer un CSV, lire les élèves, vérifier le message Kafka.
 * PostgreSQL et Kafka tournent dans Docker (Testcontainers).
 */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer",
        "spring.kafka.producer.properties.spring.json.add.type.headers=false"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ImportElevesIntegrationTest {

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
    @MockBean JwtDecoder jwtDecoder;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void importeUnFichierCsvDeBoutEnBout() throws Exception {
        String reponse = mvc.perform(post("/api/etablissement/v1/etablissements").with(role("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Lycée de Douala\",\"codeUai\":\"0123456A\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String etablissementId = json.readTree(reponse).get("id").asText();

        String csv = "matricule;nom;prenom;date_naissance;sexe;classe;niveau\n"
                + "M1;Fokou;Jean;03/05/2012;M;6e A;6e\n"
                + "M2;Ngo;Awa;2012-01-10;F;6e A;6e\n"
                + "M3;;Paul;2012-01-10;M;6e A;6e\n";
        var fichier = new MockMultipartFile("fichier", "eleves.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        String rapport = mvc.perform(multipart("/api/etablissement/v1/etablissements/" + etablissementId + "/imports")
                        .file(fichier).with(role("GESTIONNAIRE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("TERMINE_AVEC_ERREURS"))
                .andExpect(jsonPath("$.nbImportes").value(2))
                .andExpect(jsonPath("$.erreurs[0].numLigne").value(4))
                .andReturn().getResponse().getContentAsString();
        String importId = json.readTree(rapport).get("id").asText();

        mvc.perform(get("/api/etablissement/v1/imports/" + importId).with(role("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nbErreurs").value(1));

        String classes = mvc.perform(get("/api/etablissement/v1/etablissements/" + etablissementId + "/classes")
                        .with(role("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].libelle").value("6e A"))
                .andReturn().getResponse().getContentAsString();
        String classeId = json.readTree(classes).get(0).get("id").asText();

        mvc.perform(get("/api/etablissement/v1/classes/" + classeId + "/eleves").with(role("PHOTOGRAPHE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.contenu[0].nom").value("Fokou"));

        // Réimporter le même fichier : les matricules existent déjà
        mvc.perform(multipart("/api/etablissement/v1/etablissements/" + etablissementId + "/imports")
                        .file(fichier).with(role("GESTIONNAIRE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("ECHEC"));

        JsonNode evenement = lireUnMessage("eleves.importes");
        assertThat(evenement.get("type").asText()).isEqualTo("eleves.importes");
        assertThat(evenement.get("payload").get("importId").asText()).isEqualTo(importId);
        assertThat(evenement.get("payload").get("eleves")).hasSize(2);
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

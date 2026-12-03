package com.cartascol.impression;

import com.cartascol.events.Evenement;
import com.cartascol.events.LotGenere;
import com.cartascol.events.Topics;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parcours complet : lot.genere (Kafka) → ordre à imprimer → impression → livraison, avec l'historique. */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer",
        "spring.kafka.producer.properties.spring.json.add.type.headers=false"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ImpressionIntegrationTest {

    private static final String BASE = "/api/impression/v1/ordres";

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

    private final UUID imprimeur = UUID.randomUUID();

    private RequestPostProcessor role(String role) {
        return jwt().jwt(j -> j.subject(imprimeur.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private void changer(String ordreId, String corps, int attendu) throws Exception {
        mvc.perform(post(BASE + "/" + ordreId + "/statut").with(role("IMPRIMEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().is(attendu));
    }

    @Test
    void unLotGenereEstImprimePuisLivre() throws Exception {
        UUID lot = UUID.randomUUID();
        UUID etab = UUID.randomUUID();
        var evenement = Evenement.nouveau(Topics.LOT_GENERE, lot, new LotGenere(lot, etab, 30, "PDF", lot + "/lot.pdf"));
        kafka.send(Topics.LOT_GENERE, etab.toString(), evenement);
        kafka.send(Topics.LOT_GENERE, etab.toString(), evenement); // reçu deux fois : un seul ordre

        String ordreId = attendreOrdre(etab);

        changer(ordreId, "{\"statut\":\"LIVRE\"}", 409);
        changer(ordreId, "{\"statut\":\"EN_COURS\"}", 200);
        changer(ordreId, "{\"statut\":\"ANOMALIE\"}", 400);
        changer(ordreId, "{\"statut\":\"ANOMALIE\",\"commentaire\":\"bourrage papier\"}", 200);
        changer(ordreId, "{\"statut\":\"EN_COURS\"}", 200);
        changer(ordreId, "{\"statut\":\"IMPRIME\"}", 200);
        changer(ordreId, "{\"statut\":\"LIVRE\",\"commentaire\":\"remis au proviseur\"}", 200);

        mvc.perform(get(BASE + "/" + ordreId).with(role("GESTIONNAIRE")))
                .andExpect(jsonPath("$.ordre.statut").value("LIVRE"))
                .andExpect(jsonPath("$.ordre.imprimeurId").value(imprimeur.toString()))
                .andExpect(jsonPath("$.historique.length()").value(6))
                .andExpect(jsonPath("$.historique[2].commentaire").value("bourrage papier"));

        Thread.sleep(1000);
        mvc.perform(get(BASE).param("etablissementId", etab.toString()).with(role("IMPRIMEUR")))
                .andExpect(jsonPath("$.length()").value(1));
    }

    private String attendreOrdre(UUID etab) throws Exception {
        long fin = System.currentTimeMillis() + 30_000;
        while (System.currentTimeMillis() < fin) {
            JsonNode liste = json.readTree(mvc.perform(get(BASE).param("etablissementId", etab.toString())
                    .with(role("IMPRIMEUR"))).andReturn().getResponse().getContentAsString());
            if (!liste.isEmpty()) {
                assertThat(liste.get(0).get("statut").asText()).isEqualTo("A_IMPRIMER");
                return liste.get(0).get("id").asText();
            }
            Thread.sleep(300);
        }
        throw new AssertionError("aucun ordre créé après 30 s");
    }
}

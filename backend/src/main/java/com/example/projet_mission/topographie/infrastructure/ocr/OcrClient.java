package com.example.projet_mission.topographie.infrastructure.ocr;

import com.example.projet_mission.topographie.domain.exception.ImageInvalideException;
import com.example.projet_mission.topographie.domain.exception.OcrIndisponibleException;
import com.example.projet_mission.topographie.domain.model.CelluleOcr;
import com.example.projet_mission.topographie.domain.port.OcrPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

/** Adaptateur du port {@link OcrPort} : appelle le service Python FastAPI via {@link RestClient}. */
@Component
@Slf4j
public class OcrClient implements OcrPort {

    private final RestClient restClient;

    public OcrClient(@Qualifier("ocrRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public List<CelluleOcr> extraireTableau(byte[] image, String contentType) {
        // Nom de fichier fixe : le nom fourni par l'utilisateur n'est jamais transmis.
        String nomFichier = "image/png".equalsIgnoreCase(contentType) ? "fiche.png" : "fiche.jpg";

        MultipartBodyBuilder corps = new MultipartBodyBuilder();
        corps.part("file", new ByteArrayResource(image))
                .filename(nomFichier)
                .contentType(MediaType.parseMediaType(contentType));

        try {
            List<OcrResponse> reponse = restClient.post()
                    .uri("/ocr")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(corps.build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<OcrResponse>>() {
                    });
            if (reponse == null) {
                return List.of();
            }
            return reponse.stream()
                    .map(c -> new CelluleOcr(c.ligne(), c.colonne(), c.texte(), c.confiance()))
                    .toList();
        } catch (RestClientResponseException e) {
            HttpStatusCode statut = e.getStatusCode();
            log.warn("Le service OCR a répondu {} : {}", statut.value(), e.getResponseBodyAsString());
            if (statut.value() == 422 || statut.value() == 400 || statut.value() == 413 || statut.value() == 415) {
                // Image inexploitable (aucun tableau détecté, illisible...) : erreur côté utilisateur.
                throw new ImageInvalideException(
                        "L'image n'a pas pu être analysée : aucun tableau détecté ou image illisible.");
            }
            throw new OcrIndisponibleException("Le service OCR a répondu en erreur (" + statut.value() + ").", e);
        } catch (RestClientException e) {
            log.error("Service OCR injoignable : {}", e.getMessage());
            throw new OcrIndisponibleException("Le service OCR est injoignable.", e);
        }
    }
}

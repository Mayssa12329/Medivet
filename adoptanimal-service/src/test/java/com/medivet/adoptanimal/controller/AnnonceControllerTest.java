package com.medivet.adoptanimal.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.medivet.adoptanimal.model.Annonce;
import com.medivet.adoptanimal.model.StatutAnnonce;
import com.medivet.adoptanimal.exception.RessourceIntrouvableException;
import com.medivet.adoptanimal.security.JetonPublication;
import com.medivet.adoptanimal.service.AnnonceService;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnnonceController.class)
class AnnonceControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean AnnonceService annonceService;
    @MockitoBean JetonPublication jetonPublication;

    private static final String CORPS_VALIDE = """
            {"animalId":1,"puce":"250268500123456","nom":"Rex","espece":"CHIEN",
             "ageEstime":3,"localisation":"Tunis","refugeId":10}""";

    @Test
    void publier_proprietaire_renvoie201EtLocation() throws Exception {
        when(jetonPublication.utilisateurAutorise())
                .thenReturn(Optional.of(new JetonPublication.UtilisateurCourant(1L, "UTILISATEUR")));
        Annonce annonce = new Annonce();
        annonce.setId(7L);
        annonce.setStatut(StatutAnnonce.ACTIVE);
        when(annonceService.publier(any(), any())).thenReturn(annonce);

        mvc.perform(post("/api/v1/annonces").contentType(MediaType.APPLICATION_JSON).content(CORPS_VALIDE))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.statut").value("ACTIVE"));
    }

    @Test
    void publier_veterinaire_renvoie201() throws Exception {
        when(jetonPublication.utilisateurAutorise())
                .thenReturn(Optional.of(new JetonPublication.UtilisateurCourant(2L, "VETERINAIRE")));
        Annonce annonce = new Annonce();
        annonce.setId(8L);
        annonce.setStatut(StatutAnnonce.ACTIVE);
        when(annonceService.publier(any(), any())).thenReturn(annonce);

        mvc.perform(post("/api/v1/annonces").contentType(MediaType.APPLICATION_JSON).content(CORPS_VALIDE))
                .andExpect(status().isCreated());
    }

    @Test
    void publier_roleNonAutorise_renvoie403() throws Exception {
        when(jetonPublication.utilisateurAutorise()).thenReturn(Optional.empty());

        mvc.perform(post("/api/v1/annonces").contentType(MediaType.APPLICATION_JSON).content(CORPS_VALIDE))
                .andExpect(status().isForbidden());
    }

    @Test
    void publier_puceInvalide_renvoie400AvecDetails() throws Exception {
        mvc.perform(post("/api/v1/annonces").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"animalId":1,"puce":"123","nom":"Rex","espece":"CHIEN","refugeId":10}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").isNotEmpty());
    }

    @Test
    void publier_valide_renvoie201EtLocation() throws Exception {
        when(jetonPublication.utilisateurAutorise())
                .thenReturn(Optional.of(new JetonPublication.UtilisateurCourant(1L, "UTILISATEUR")));
        Annonce annonce = new Annonce();
        annonce.setId(7L);
        annonce.setStatut(StatutAnnonce.ACTIVE);
        when(annonceService.publier(any(), any())).thenReturn(annonce);

        mvc.perform(post("/api/v1/annonces").contentType(MediaType.APPLICATION_JSON).content(CORPS_VALIDE))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.statut").value("ACTIVE"));
    }

    @Test
    void trouver_inconnue_renvoie404() throws Exception {
        when(annonceService.trouver(99L)).thenThrow(new RessourceIntrouvableException("Annonce 99 introuvable"));

        mvc.perform(get("/api/v1/annonces/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}

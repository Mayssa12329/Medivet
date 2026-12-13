package com.medivet.adoptanimal.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.medivet.adoptanimal.dto.AnnonceRequest;
import com.medivet.adoptanimal.dto.AnnonceResponse;
import com.medivet.adoptanimal.model.Annonce;
import com.medivet.adoptanimal.security.JetonPublication;
import com.medivet.adoptanimal.service.AnnonceService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/annonces")
@RequiredArgsConstructor
public class AnnonceController {

    private final AnnonceService annonceService;
    private final JetonPublication jetonPublication;

    /**
     * Publication d'une annonce d'adoption.
     * Seuls le proprietaire (UTILISATEUR) et le veterinaire (VETERINAIRE) sont autorises.
     */
    @PostMapping
    public ResponseEntity<AnnonceResponse> publier(@Valid @RequestBody AnnonceRequest request) {
        JetonPublication.UtilisateurCourant acteur = jetonPublication.utilisateurAutorise()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Seuls le proprietaire et le veterinaire peuvent mettre un animal a l'adoption"));
        Annonce annonce = annonceService.publier(request, acteur.userId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(annonce.getId()).toUri();
        return ResponseEntity.created(location).body(AnnonceResponse.from(annonce));
    }

    @GetMapping
    public List<AnnonceResponse> rechercher(
            @RequestParam(required = false) String espece,
            @RequestParam(required = false) String localisation,
            @RequestParam(required = false) Integer ageMax) {
        return annonceService.rechercher(espece, localisation, ageMax).stream()
                .map(AnnonceResponse::from).toList();
    }

    @GetMapping("/{id}")
    public AnnonceResponse trouver(@PathVariable Long id) {
        return AnnonceResponse.from(annonceService.trouver(id));
    }

    /** Relance la vérification d'une annonce restée en VERIFICATION_EN_ATTENTE (après une panne). */
    @PostMapping("/{id}/verifications")
    public AnnonceResponse reverifier(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long acteurId) {
        return AnnonceResponse.from(annonceService.reverifier(id, acteurId));
    }
}

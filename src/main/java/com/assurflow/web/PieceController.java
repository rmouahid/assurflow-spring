package com.assurflow.web;

import com.assurflow.model.PieceJustificative;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.StockagePieces;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Accès aux pièces du client propriétaire, des agents et des administrateurs. */
@Controller
public class PieceController {

    private final StockagePieces stockage;

    public PieceController(StockagePieces stockage) {
        this.stockage = stockage;
    }

    @GetMapping({"/fichiers/{id:\\d{1,18}}", "/pieces/{id:\\d{1,18}}"})
    public ResponseEntity<Resource> telecharger(@PathVariable Long id,
                                                @AuthenticationPrincipal CompteUtilisateur compte) {
        if (compte == null) {
            throw new IntrouvableException(StockagePieces.PIECE_INTROUVABLE);
        }
        PieceJustificative piece = stockage.trouver(id, compte.getRole(), compte.getClientId());
        Resource fichier = new FileSystemResource(stockage.fichierDe(piece));
        String disposition = ContentDisposition.inline()
                .filename(piece.getNomOriginal(), StandardCharsets.UTF_8)
                .build().toString();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(piece.getTypeMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(fichier);
    }

    @ExceptionHandler(IntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }
}

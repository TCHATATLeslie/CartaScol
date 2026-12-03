package com.cartascol.etablissement.adapter.in;

import com.cartascol.etablissement.domain.exception.ConflitException;
import com.cartascol.etablissement.domain.exception.DonneeInvalideException;
import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.exception.RessourceIntrouvableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/** Transforme les exceptions métier en réponses HTTP au format ProblemDetail (RFC 7807). */
@RestControllerAdvice
public class GestionErreurs {

    @ExceptionHandler(DonneeInvalideException.class)
    ProblemDetail donneeInvalide(DonneeInvalideException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        p.setProperty("champ", e.getChamp());
        return p;
    }

    @ExceptionHandler(FichierIllisibleException.class)
    ProblemDetail fichierIllisible(FichierIllisibleException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ProblemDetail fichierAbsent(MissingServletRequestPartException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "fichier absent : champ « fichier » attendu");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail fichierTropGros(MaxUploadSizeExceededException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "fichier trop volumineux");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail requeteInvalide(MethodArgumentNotValidException e) {
        var erreur = e.getBindingResult().getFieldErrors().stream().findFirst();
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                erreur.map(f -> f.getField() + " : " + f.getDefaultMessage()).orElse("requête invalide"));
        erreur.ifPresent(f -> p.setProperty("champ", f.getField()));
        return p;
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    ProblemDetail introuvable(RessourceIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ConflitException.class)
    ProblemDetail conflit(ConflitException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}

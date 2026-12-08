package com.cartascol.image.adapter.in.web;

import com.cartascol.image.domain.exception.DonneeInvalideException;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import com.cartascol.image.domain.exception.RessourceIntrouvableException;
import com.cartascol.image.domain.exception.TransitionInterditeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/** Transforme les exceptions en réponses HTTP au format ProblemDetail (RFC 7807). */
@RestControllerAdvice
public class GestionErreurs {

    @ExceptionHandler(DonneeInvalideException.class)
    ProblemDetail donneeInvalide(DonneeInvalideException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        p.setProperty("champ", e.getChamp());
        return p;
    }

    @ExceptionHandler(PhotoInexploitableException.class)
    ProblemDetail photoInexploitable(PhotoInexploitableException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        p.setProperty("champ", "fichier");
        return p;
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ProblemDetail fichierAbsent(MissingServletRequestPartException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "fichier absent : champ « fichier » attendu");
        p.setProperty("champ", "fichier");
        return p;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ProblemDetail parametreAbsent(MissingServletRequestParameterException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "paramètre obligatoire absent : " + e.getParameterName());
        p.setProperty("champ", e.getParameterName());
        return p;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail parametreIllisible(MethodArgumentTypeMismatchException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "valeur incorrecte pour " + e.getName());
        p.setProperty("champ", e.getName());
        return p;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail fichierTropGros(MaxUploadSizeExceededException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "fichier trop volumineux");
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    ProblemDetail introuvable(RessourceIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(TransitionInterditeException.class)
    ProblemDetail transitionInterdite(TransitionInterditeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}

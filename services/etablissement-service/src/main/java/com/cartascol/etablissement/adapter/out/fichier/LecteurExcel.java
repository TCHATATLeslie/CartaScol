package com.cartascol.etablissement.adapter.out.fichier;

import com.cartascol.etablissement.application.port.out.LecteurFichierEleves;
import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.model.LigneEleve;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Lit la première feuille d'un fichier Excel (.xlsx ou .xls). */
@Component
public class LecteurExcel implements LecteurFichierEleves {

    private final DataFormatter formatteur = new DataFormatter();

    @Override
    public boolean accepte(String nomFichier) {
        String nom = nomFichier.toLowerCase();
        return nom.endsWith(".xlsx") || nom.endsWith(".xls");
    }

    @Override
    public List<LigneEleve> lire(InputStream contenu) {
        try (Workbook classeur = WorkbookFactory.create(contenu)) {
            Sheet feuille = classeur.getSheetAt(0);
            Row entete = feuille.getRow(feuille.getFirstRowNum());
            if (entete == null) {
                throw new FichierIllisibleException("fichier vide");
            }
            List<String> titres = new ArrayList<>();
            for (int c = 0; c < entete.getLastCellNum(); c++) {
                titres.add(texte(entete.getCell(c)));
            }
            ColonnesFichier colonnes = ColonnesFichier.depuisEntete(titres);

            List<LigneEleve> lignes = new ArrayList<>();
            for (int r = entete.getRowNum() + 1; r <= feuille.getLastRowNum(); r++) {
                Row ligne = feuille.getRow(r);
                if (ligne == null || estVide(ligne)) {
                    continue;
                }
                lignes.add(colonnes.ligne(r + 1, c -> texte(ligne.getCell(c))));
            }
            return lignes;
        } catch (IOException | RuntimeException e) {
            if (e instanceof FichierIllisibleException f) {
                throw f;
            }
            throw new FichierIllisibleException("fichier Excel illisible : " + e.getMessage(), e);
        }
    }

    /** Une date saisie comme date dans Excel est rendue au format 2012-05-03. */
    private String texte(Cell cellule) {
        if (cellule == null) {
            return null;
        }
        if (cellule.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cellule)) {
            return cellule.getLocalDateTimeCellValue().toLocalDate().toString();
        }
        return formatteur.formatCellValue(cellule);
    }

    private boolean estVide(Row ligne) {
        for (int c = 0; c < ligne.getLastCellNum(); c++) {
            String v = texte(ligne.getCell(c));
            if (v != null && !v.isBlank()) {
                return false;
            }
        }
        return true;
    }
}

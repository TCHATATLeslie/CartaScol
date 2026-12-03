package com.cartascol.etablissement.adapter.out.fichier;

import com.cartascol.etablissement.domain.exception.FichierIllisibleException;
import com.cartascol.etablissement.domain.model.LigneEleve;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LecteurExcelTest {

    private final LecteurExcel lecteur = new LecteurExcel();

    @Test
    void accepteLesFichiersExcel() {
        assertThat(lecteur.accepte("eleves.XLSX")).isTrue();
        assertThat(lecteur.accepte("eleves.xls")).isTrue();
        assertThat(lecteur.accepte("eleves.csv")).isFalse();
    }

    @Test
    void litLesLignesEtConvertitLesDatesExcel() throws IOException {
        byte[] fichier;
        try (Workbook wb = new XSSFWorkbook(); var sortie = new ByteArrayOutputStream()) {
            Sheet feuille = wb.createSheet("Élèves");
            ecrire(feuille.createRow(0), "Matricule", "Nom", "Prénom", "Date de naissance", "Sexe", "Classe", "Niveau");
            Row r1 = feuille.createRow(1);
            ecrire(r1, "M1", "Fokou", "Jean", null, "M", "6e A", "6e");
            CellStyle date = wb.createCellStyle();
            date.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat("dd/mm/yyyy"));
            r1.createCell(3).setCellValue(LocalDate.of(2012, 5, 3));
            r1.getCell(3).setCellStyle(date);
            feuille.createRow(2); // ligne vide ignorée
            Row r3 = feuille.createRow(3);
            ecrire(r3, "", "", "", "", "", "", "");
            Row r4 = feuille.createRow(4);
            ecrire(r4, "1002", "Ngo", "Awa", "10/01/2012", "F", "6e B", null);
            r4.createCell(0).setCellValue(1002); // matricule saisi comme nombre
            wb.write(sortie);
            fichier = sortie.toByteArray();
        }

        List<LigneEleve> lignes = lecteur.lire(new ByteArrayInputStream(fichier));

        assertThat(lignes).containsExactly(
                new LigneEleve(2, "M1", "Fokou", "Jean", "2012-05-03", "M", "6e A", "6e"),
                new LigneEleve(5, "1002", "Ngo", "Awa", "10/01/2012", "F", "6e B", null));
    }

    @Test
    void refuseUnClasseurSansEntete() throws IOException {
        byte[] fichier;
        try (Workbook wb = new XSSFWorkbook(); var sortie = new ByteArrayOutputStream()) {
            wb.createSheet("vide");
            wb.write(sortie);
            fichier = sortie.toByteArray();
        }
        assertThatThrownBy(() -> lecteur.lire(new ByteArrayInputStream(fichier)))
                .isInstanceOf(FichierIllisibleException.class)
                .hasMessageContaining("vide");
    }

    @Test
    void refuseUnFichierQuiNEstPasUnClasseur() {
        assertThatThrownBy(() -> lecteur.lire(new ByteArrayInputStream("pas excel".getBytes())))
                .isInstanceOf(FichierIllisibleException.class)
                .hasMessageContaining("Excel");
    }

    private static void ecrire(Row ligne, String... valeurs) {
        for (int i = 0; i < valeurs.length; i++) {
            if (valeurs[i] != null) {
                ligne.createCell(i).setCellValue(valeurs[i]);
            }
        }
    }
}

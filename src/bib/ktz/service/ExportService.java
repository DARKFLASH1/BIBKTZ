package bib.ktz.service;

import bib.ktz.dao.AmendeDAO;
import bib.ktz.dao.EmpruntDAO;
import bib.ktz.dao.LivreDAO;
import bib.ktz.model.Amende;
import bib.ktz.model.Emprunt;
import bib.ktz.model.enums.StatutAmende;

// Apache POI — imports spécifiques (évite collision avec iText Table/Cell)
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

// iText 7 — imports spécifiques
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.borders.Border;
import org.apache.poi.ss.usermodel.HorizontalAlignment;

import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service d'export de rapports en PDF et Excel.
 */
public class ExportService {

    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String TITRE_APP = "Bibliothèque ESTA";

    private static final DeviceRgb COULEUR_ENTETE  = new DeviceRgb(44, 62, 80);    // #2c3e50
    private static final DeviceRgb COULEUR_LIGNE   = new DeviceRgb(236, 240, 241); // #ecf0f1
    private static final DeviceRgb COULEUR_ALERTE  = new DeviceRgb(255, 204, 153); // ambre pour amendes impayées
    private final EmpruntDAO empruntDAO;
    private final AmendeDAO  amendeDAO;
    private final LivreDAO   livreDAO;

    public ExportService() {
        this.empruntDAO = new EmpruntDAO();
        this.amendeDAO  = new AmendeDAO();
        this.livreDAO   = new LivreDAO();   // utilisé pour trouverLivresPopulaires()
    }

    // ================================================================
    //  EXPORT PDF
    // ================================================================


    public void exporterEmpruntsEnRetardPDF(String cheminFichier) throws Exception {
        List<Emprunt> retards = empruntDAO.trouverEnRetard();

        try (PdfWriter writer = new PdfWriter(cheminFichier);
             PdfDocument pdf  = new PdfDocument(writer);
             Document doc     = new Document(pdf)) {

            ajouterEntete(doc, "Rapport — Emprunts en retard");
            ajouterSousTitre(doc, "Généré le " + LocalDate.now().format(FMT_DATE)
                                   + " | " + retards.size() + " emprunt(s) en retard");

            if (retards.isEmpty()) {
                doc.add(new Paragraph("Aucun emprunt en retard.")
                    .setFontColor(ColorConstants.DARK_GRAY).setMarginTop(20));
            } else {
                float[] largeurs = {1.5f, 1.5f, 3f, 2f, 2f, 1.5f};
                Table table = new Table(UnitValue.createPercentArray(largeurs)).useAllAvailableWidth();
                ajouterLigneEnteteTable(table,
                    "Nom", "Prénom", "Livre", "Date début", "Date prévue", "Jours retard");

                boolean pair = false;
                for (Emprunt e : retards) {
                    long joursRetard = java.time.temporal.ChronoUnit.DAYS.between(
                        e.getDateRetourPrevue(), LocalDate.now());
                    DeviceRgb fond = pair ? COULEUR_LIGNE : new DeviceRgb(255, 255, 255);
                    String nom    = e.getUtilisateur() != null ? e.getUtilisateur().getNom() : "—";
                    String prenom = e.getUtilisateur() != null ? e.getUtilisateur().getPrenom() : "—";
                    String titre  = (e.getExemplaire() != null && e.getExemplaire().getLivre() != null)
                                    ? e.getExemplaire().getLivre().getTitre() : "—";
                    ajouterLigneTable(table, fond,
                        nom,
                        prenom,
                        titre,
                        e.getDateDebut().format(FMT_DATE),
                        e.getDateRetourPrevue().format(FMT_DATE),
                        joursRetard + " j"
                    );
                    pair = !pair;
                }
                doc.add(table);
            }
            ajouterPiedDePage(doc);
        }
    }

    public void exporterLivresPopulairesPDF(String cheminFichier) throws Exception {
        List<LivreDAO.LivrePopulaire> classement = livreDAO.trouverLivresPopulaires(20);

        try (PdfWriter writer = new PdfWriter(cheminFichier);
             PdfDocument pdf  = new PdfDocument(writer);
             Document doc     = new Document(pdf)) {

            ajouterEntete(doc, "Rapport — Livres les plus populaires (Top 20)");
            ajouterSousTitre(doc, "Généré le " + LocalDate.now().format(FMT_DATE)
                                   + " (emprunts + réservations)");

            float[] largeurs = {0.5f, 3f, 1.5f, 1.5f};
            Table table = new Table(UnitValue.createPercentArray(largeurs)).useAllAvailableWidth();
            ajouterLigneEnteteTable(table, "#", "Titre", "Emprunts", "Réservations");

            int rang = 1;
            boolean pair = false;
            for (LivreDAO.LivrePopulaire lp : classement) {
                DeviceRgb fond = pair ? COULEUR_LIGNE : new DeviceRgb(255, 255, 255);
                ajouterLigneTable(table, fond,
                    String.valueOf(rang++),
                    lp.getTitre(),
                    String.valueOf(lp.getNombreEmprunts()),
                    String.valueOf(lp.getNombreReservations())
                );
                pair = !pair;
            }
            doc.add(table);
            ajouterPiedDePage(doc);
        }
    }

    public void exporterAmendesPDF(String cheminFichier) throws Exception {
        List<Amende> amendes = amendeDAO.trouverTous();

        try (PdfWriter writer = new PdfWriter(cheminFichier);
             PdfDocument pdf  = new PdfDocument(writer);
             Document doc     = new Document(pdf)) {

            long nbImpayees = amendes.stream()
                .filter(a -> a.getStatut() == StatutAmende.EN_ATTENTE)
                .count();
            double totalImpaye = amendes.stream()
                .filter(a -> a.getStatut() == StatutAmende.EN_ATTENTE)
                .mapToDouble(Amende::getMontant)
                .sum();

            ajouterEntete(doc, "Rapport — Amendes");
            ajouterSousTitre(doc, "Généré le " + LocalDate.now().format(FMT_DATE)
                + " | " + amendes.size() + " amende(s) — " + nbImpayees
                + " impayée(s) — Total impayé : " + String.format("%.0f FCFA", totalImpaye));

            if (amendes.isEmpty()) {
                doc.add(new Paragraph("Aucune amende enregistrée.")
                    .setFontColor(ColorConstants.DARK_GRAY).setMarginTop(20));
            } else {
                float[] largeurs = {0.5f, 2f, 1.5f, 2f, 1.5f};
                Table table = new Table(UnitValue.createPercentArray(largeurs)).useAllAvailableWidth();
                ajouterLigneEnteteTable(table, "ID", "Montant (FCFA)", "Date", "Raison", "Statut");

                boolean pair = false;
                for (Amende a : amendes) {
                    // Les amendes EN_ATTENTE sont mises en évidence en fond ambré
                    boolean impayee = a.getStatut() == bib.ktz.model.enums.StatutAmende.EN_ATTENTE;
                    DeviceRgb fond = impayee ? COULEUR_ALERTE
                                             : (pair ? COULEUR_LIGNE : new DeviceRgb(255, 255, 255));
                    ajouterLigneTable(table, fond,
                        String.valueOf(a.getId()),
                        String.format("%.0f", a.getMontant()),
                        a.getDate().format(FMT_DATE),
                        a.getRaison() != null ? a.getRaison() : "—",
                        a.getStatut().name()
                    );
                    pair = !pair;
                }
                doc.add(table);
            }
            ajouterPiedDePage(doc);
        }
    }

    // ================================================================
    //  EXPORT EXCEL (XLSX)
    // ================================================================


    public void exporterEmpruntsExcel(String cheminFichier) throws Exception {
        List<Emprunt> emprunts = empruntDAO.trouverTous();

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            XSSFSheet sheet = wb.createSheet("Emprunts");
            CellStyle styleEntete = creerStyleEnteteExcel(wb);
            CellStyle styleNormal = creerStyleNormalExcel(wb);
            CellStyle styleRetard = creerStyleRetardExcel(wb);

            String[] colonnes = {"ID", "Utilisateur", "Livre", "Date début",
                                  "Date retour prévue", "Date retour réelle", "Statut"};
            Row entete = sheet.createRow(0);
            for (int i = 0; i < colonnes.length; i++) {
                org.apache.poi.ss.usermodel.Cell c = entete.createCell(i);
                c.setCellValue(colonnes[i]);
                c.setCellStyle(styleEntete);
            }

            int ligne = 1;
            for (Emprunt e : emprunts) {
                Row row = sheet.createRow(ligne++);
                CellStyle style = "EN_RETARD".equals(e.getStatut().name()) ? styleRetard : styleNormal;
                setCellValue(row, 0, e.getId(), style);
                setCellValue(row, 1, e.getUtilisateur() != null ? e.getUtilisateur().getNomComplet() : "—", style);
                setCellValue(row, 2, (e.getExemplaire() != null && e.getExemplaire().getLivre() != null)
                    ? e.getExemplaire().getLivre().getTitre() : "—", style);
                setCellValue(row, 3, e.getDateDebut().format(FMT_DATE), style);
                setCellValue(row, 4, e.getDateRetourPrevue().format(FMT_DATE), style);
                setCellValue(row, 5, e.getDateRetourReelle() != null
                    ? e.getDateRetourReelle().format(FMT_DATE) : "—", style);
                setCellValue(row, 6, e.getStatut().name(), style);
            }

            for (int i = 0; i < colonnes.length; i++) sheet.autoSizeColumn(i);
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, colonnes.length - 1));

            try (FileOutputStream out = new FileOutputStream(cheminFichier)) {
                wb.write(out);
            }
        }
    }

    public void exporterLivresPopulairesExcel(String cheminFichier) throws Exception {
        List<LivreDAO.LivrePopulaire> classement = livreDAO.trouverLivresPopulaires(-1); // sans limite

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            XSSFSheet sheet = wb.createSheet("Livres populaires");
            CellStyle styleEntete = creerStyleEnteteExcel(wb);
            CellStyle styleNormal = creerStyleNormalExcel(wb);

            String[] colonnes = {"Rang", "Titre", "Auteur", "Emprunts", "Réservations"};
            Row entete = sheet.createRow(0);
            for (int i = 0; i < colonnes.length; i++) {
                org.apache.poi.ss.usermodel.Cell c = entete.createCell(i);
                c.setCellValue(colonnes[i]);
                c.setCellStyle(styleEntete);
            }

            int rang = 1;
            for (LivreDAO.LivrePopulaire lp : classement) {
                Row row = sheet.createRow(rang);
                setCellValue(row, 0, rang, styleNormal);
                setCellValue(row, 1, lp.getTitre(), styleNormal);
                setCellValue(row, 2, lp.getAuteur(), styleNormal);
                setCellValue(row, 3, lp.getNombreEmprunts(), styleNormal);
                setCellValue(row, 4, lp.getNombreReservations(), styleNormal);
                rang++;
            }

            for (int i = 0; i < colonnes.length; i++) sheet.autoSizeColumn(i);
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, colonnes.length - 1));

            try (FileOutputStream out = new FileOutputStream(cheminFichier)) {
                wb.write(out);
            }
        }
    }

    public void exporterAmendesExcel(String cheminFichier) throws Exception {
        List<Amende> amendes = amendeDAO.trouverTous();

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            XSSFSheet sheet = wb.createSheet("Amendes");
            CellStyle styleEntete  = creerStyleEnteteExcel(wb);
            CellStyle styleNormal  = creerStyleNormalExcel(wb);
            CellStyle styleAmbreExcel = creerStyleAmbreExcel(wb); // ambre = impayée

            String[] colonnes = {"ID", "Montant (FCFA)", "Date", "Raison", "Statut"};
            Row entete = sheet.createRow(0);
            for (int i = 0; i < colonnes.length; i++) {
                org.apache.poi.ss.usermodel.Cell c = entete.createCell(i);
                c.setCellValue(colonnes[i]);
                c.setCellStyle(styleEntete);
            }

            int ligne = 1;
            for (Amende a : amendes) {
                Row row = sheet.createRow(ligne++);
                boolean impayee = a.getStatut() == StatutAmende.EN_ATTENTE;
                CellStyle style = impayee ? styleAmbreExcel : styleNormal;
                setCellValue(row, 0, a.getId(), style);
                setCellValue(row, 1, String.format("%.0f", a.getMontant()), style);
                setCellValue(row, 2, a.getDate().format(FMT_DATE), style);
                setCellValue(row, 3, a.getRaison() != null ? a.getRaison() : "—", style);
                setCellValue(row, 4, a.getStatut().name(), style);
            }

            for (int i = 0; i < colonnes.length; i++) sheet.autoSizeColumn(i);
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, colonnes.length - 1));

            try (FileOutputStream out = new FileOutputStream(cheminFichier)) {
                wb.write(out);
            }
        }
    }


    private void ajouterEntete(Document doc, String titre) {
        doc.add(new Paragraph(TITRE_APP + "\n" + titre)
            .setFontColor(ColorConstants.WHITE)
            .setFontSize(16).setBold()
            .setTextAlignment(TextAlignment.CENTER)
            .setBackgroundColor(COULEUR_ENTETE)
            .setPadding(15));
    }

    private void ajouterSousTitre(Document doc, String texte) {
        doc.add(new Paragraph(texte)
            .setFontColor(ColorConstants.DARK_GRAY)
            .setFontSize(10)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginBottom(15));
    }

    private void ajouterPiedDePage(Document doc) {
        doc.add(new Paragraph("\nDocument généré automatiquement par le Système de Gestion de Bibliothèque ESTA")
            .setFontSize(8).setFontColor(ColorConstants.GRAY)
            .setTextAlignment(TextAlignment.CENTER));
    }

    private void ajouterLigneEnteteTable(Table table, String... valeurs) {
        for (String v : valeurs) {
            table.addHeaderCell(new Cell()
                .add(new Paragraph(v).setBold().setFontColor(ColorConstants.WHITE).setFontSize(10))
                .setBackgroundColor(COULEUR_ENTETE)
                .setBorder(Border.NO_BORDER)
                .setPadding(6));
        }
    }

    private void ajouterLigneTable(Table table, DeviceRgb fond, String... valeurs) {
        for (String v : valeurs) {
            table.addCell(new Cell()
                .add(new Paragraph(v != null ? v : "—").setFontSize(9))
                .setBackgroundColor(fond)
                .setBorder(Border.NO_BORDER)
                .setPadding(5));
        }
    }


    private CellStyle creerStyleEnteteExcel(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 44, (byte) 62, (byte) 80}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private CellStyle creerStyleNormalExcel(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle creerStyleRetardExcel(XSSFWorkbook wb) {
        CellStyle style = creerStyleNormalExcel(wb);
        // Rouge clair pour emprunts en retard
        style.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 255, (byte) 204, (byte) 204}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle creerStyleAmbreExcel(XSSFWorkbook wb) {
        CellStyle style = creerStyleNormalExcel(wb);
        // Ambré pour amendes impayées
        style.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 255, (byte) 220, (byte) 153}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private void setCellValue(Row row, int col, Object val, CellStyle style) {
        org.apache.poi.ss.usermodel.Cell c = row.createCell(col);
        if (val instanceof Integer)  c.setCellValue((Integer) val);
        else if (val instanceof Long) c.setCellValue((Long) val);
        else                          c.setCellValue(val != null ? val.toString() : "");
        c.setCellStyle(style);
    }
}

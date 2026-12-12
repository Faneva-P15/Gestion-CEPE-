package org.example.util;


import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

import org.example.dao.MatiereDAO;
import org.example.model.Eleve;
import org.example.model.Matiere;
import org.example.model.Note;

import java.io.FileNotFoundException;
import java.util.List;

public class RelevePDFGenerator {

    private final MatiereDAO matiereDAO = new MatiereDAO();

    public void genererReleve(Eleve eleve, List<Note> notes, String anneeScolaire,
                              String nomEcole, String cheminFichier) throws FileNotFoundException {

        PdfWriter writer = new PdfWriter(cheminFichier);
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc, PageSize.A4);

        // En-tête
        document.add(new Paragraph("Année scolaire : " + anneeScolaire));
        document.add(new Paragraph("Nom : " + eleve.getNom()));
        document.add(new Paragraph("Prénoms : " + eleve.getPrenom()));
        document.add(new Paragraph("Ecole : " + nomEcole));
        document.add(new Paragraph(" "));

        // Tableau
        Table table = new Table(UnitValue.createPercentArray(new float[]{3, 2, 2, 2}));
        table.setWidth(UnitValue.createPercentValue(100));

        table.addHeaderCell(new Cell().add(new Paragraph("Matière")));
        table.addHeaderCell(new Cell().add(new Paragraph("Coefficient")));
        table.addHeaderCell(new Cell().add(new Paragraph("Note")));
        table.addHeaderCell(new Cell().add(new Paragraph("Note pondérée")));

        double sommeNotesPonderees = 0;
        double sommeCoefficients = 0;

        for (Note note : notes) {
            Matiere matiere = matiereDAO.findById(note.getNumMat());
            if (matiere == null) continue;

            double pondere = note.getNote() * matiere.getCoef();
            sommeNotesPonderees += pondere;
            sommeCoefficients += matiere.getCoef();

            table.addCell(new Cell().add(new Paragraph(matiere.getDesignMat())));
            table.addCell(new Cell().add(new Paragraph(String.valueOf(matiere.getCoef()))).setTextAlignment(TextAlignment.CENTER));
            table.addCell(new Cell().add(new Paragraph(String.valueOf((int) note.getNote()))).setTextAlignment(TextAlignment.CENTER));
            table.addCell(new Cell().add(new Paragraph(String.valueOf((int) pondere))).setTextAlignment(TextAlignment.CENTER));
        }

        document.add(table);

        double moyenne = sommeCoefficients == 0 ? 0 : sommeNotesPonderees / sommeCoefficients;

        document.add(new Paragraph(" "));
        document.add(new Paragraph("Total points pondérés : " + (int) sommeNotesPonderees));
        document.add(new Paragraph(String.format("Moyenne : %.2f", moyenne)).setBold());

        document.close();
        System.out.println("Relevé PDF généré : " + cheminFichier);
    }
}

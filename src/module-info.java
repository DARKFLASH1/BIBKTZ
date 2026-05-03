
module Bibliotheques {
    // Dépendances Java standard
    requires java.sql;

    // JavaFX
    requires javafx.fxml;
    requires javafx.controls;
    requires javafx.graphics;

    // Apache POI — export Excel (XLSX)
    requires org.apache.poi.poi;           // poi-5.2.3.jar (base)
    requires org.apache.poi.ooxml;         // poi-ooxml-5.2.3.jar
    requires org.apache.poi.ooxml.schemas; // poi-ooxml-lite-5.2.3.jar

    // iText 7 — export PDF
    requires kernel;    // kernel-7.2.5.jar
    requires layout;    // layout-7.2.5.jar
    requires io;        // io-7.2.5.jar
    requires commons;   // commons-7.2.5.jar

    // Logging (requis par iText)
    requires org.slf4j;

    // JavaFX base
    requires javafx.base;

    // Ouverture des packages pour JavaFX (réflexion FXML)
    opens application        to javafx.graphics, javafx.fxml;
    opens bib.ktz.controller to javafx.fxml;
    opens bib.ktz.model      to javafx.base;
    opens bib.ktz.model.enums to javafx.base;

    // Ouverture du package service (accès réflexif depuis les controllers)
    opens bib.ktz.service    to javafx.fxml;
}

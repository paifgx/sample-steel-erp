package de.hkm.steelerp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Hauptklasse des HKM Steel-ERP-Systems.
 *
 * Das System verwaltet Produktionsauftraege, Qualitaetsmessungen,
 * Hochofen-Telemetrie, Instandhaltung und die SAP-Anbindung
 * fuer die Huettenwerke Krupp Mannesmann GmbH in Duisburg.
 */
@SpringBootApplication
@EnableScheduling
public class SteelErpApplication {

    public static void main(String[] args) {
        SpringApplication.run(SteelErpApplication.class, args);
    }
}

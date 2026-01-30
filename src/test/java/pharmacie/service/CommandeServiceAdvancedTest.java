package pharmacie.service;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pharmacie.dao.CommandeRepository;
import pharmacie.dao.LigneRepository;
import pharmacie.dao.MedicamentRepository;
import pharmacie.entity.Ligne;
import pharmacie.entity.Medicament;

@SpringBootTest
@Transactional
class CommandeServiceAdvancedTest {
    @Autowired
    private CommandeService service;
    @Autowired
    private MedicamentRepository medicamentDao;
    @Autowired
    private LigneRepository ligneDao;
    @Autowired
    private CommandeRepository commandeDao;

    @Test
    void testAjouterLigneAjouteEtIncrementeUnitesCommandees() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        int initialCommandees = medicament.getUnitesCommandees();
        int quantite = 5;
        Ligne ligne = service.ajouterLigne(commande.getNumero(), medicament.getReference(), quantite);
        assertEquals(quantite, ligne.getQuantite());
        Medicament updated = medicamentDao.findById(medicament.getReference()).orElseThrow();
        assertEquals(initialCommandees + quantite, updated.getUnitesCommandees());
    }

    @Test
    void testAjouterLigneAdditionneSiDejaPresente() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        service.ajouterLigne(commande.getNumero(), medicament.getReference(), 2);
        Ligne ligne2 = service.ajouterLigne(commande.getNumero(), medicament.getReference(), 3);
        assertEquals(5, ligne2.getQuantite());
    }

    @Test
    void testSupprimerLigneDecrementeUnitesCommandees() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        Ligne ligne = service.ajouterLigne(commande.getNumero(), medicament.getReference(), 4);
        int avant = medicamentDao.findById(medicament.getReference()).orElseThrow().getUnitesCommandees();
        service.supprimerLigne(ligne.getId());
        int apres = medicamentDao.findById(medicament.getReference()).orElseThrow().getUnitesCommandees();
        assertEquals(avant - 4, apres);
        assertTrue(ligneDao.findById(ligne.getId()).isEmpty());
    }

    @Test
    void testEnregistreExpeditionMetAJourStockEtDate() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        int stockAvant = medicament.getUnitesEnStock();
        int commandeesAvant = medicament.getUnitesCommandees();
        int quantite = 2;
        service.ajouterLigne(commande.getNumero(), medicament.getReference(), quantite);
        var updated = service.enregistreExpedition(commande.getNumero());
        Medicament medMaj = medicamentDao.findById(medicament.getReference()).orElseThrow();
        assertNotNull(updated.getEnvoyeele());
        assertEquals(stockAvant - quantite, medMaj.getUnitesEnStock());
        assertEquals(commandeesAvant, medMaj.getUnitesCommandees() + quantite, "unitesCommandees doit être décrémenté de la quantité expédiée");
        assertEquals(commandeesAvant - quantite, medMaj.getUnitesCommandees(), "unitesCommandees doit être diminué de la quantité expédiée");
    }

    @Test
    void testAjouterLigneCommandeEnvoyeeException() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        service.ajouterLigne(commande.getNumero(), medicament.getReference(), 1);
        service.enregistreExpedition(commande.getNumero());
        assertThrows(IllegalStateException.class, () ->
            service.ajouterLigne(commande.getNumero(), medicament.getReference(), 1)
        );
    }

    @Test
    void testSupprimerLigneCommandeEnvoyeeException() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        Ligne ligne = service.ajouterLigne(commande.getNumero(), medicament.getReference(), 1);
        service.enregistreExpedition(commande.getNumero());
        assertThrows(IllegalStateException.class, () ->
            service.supprimerLigne(ligne.getId())
        );
    }

    @Test
    void testEnregistreExpeditionDejaEnvoyeeException() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        service.ajouterLigne(commande.getNumero(), medicament.getReference(), 1);
        service.enregistreExpedition(commande.getNumero());
        assertThrows(IllegalStateException.class, () ->
            service.enregistreExpedition(commande.getNumero())
        );
    }

    @Test
    void testAjouterLigneMedicamentIndisponible() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        medicament.setIndisponible(true);
        medicamentDao.save(medicament);
        assertThrows(IllegalStateException.class, () ->
            service.ajouterLigne(commande.getNumero(), medicament.getReference(), 1)
        );
    }

    @Test
    void testAjouterLigneMedicamentStockInsuffisant() {
        var commande = service.creerCommande("0COM");
        var medicament = medicamentDao.findAll().get(0);
        medicament.setUnitesEnStock(0);
        medicament.setUnitesCommandees(0);
        medicamentDao.save(medicament);
        assertThrows(IllegalStateException.class, () ->
            service.ajouterLigne(commande.getNumero(), medicament.getReference(), 1)
        );
    }

    @Test
    void testAjouterLigneCommandeOuMedicamentInexistant() {
        assertThrows(NoSuchElementException.class, () ->
            service.ajouterLigne(99999, 1, 1)
        );
        assertThrows(NoSuchElementException.class, () ->
            service.ajouterLigne(1, 99999, 1)
        );
    }
}

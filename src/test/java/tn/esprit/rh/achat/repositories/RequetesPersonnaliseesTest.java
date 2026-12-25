package tn.esprit.rh.achat.repositories;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import tn.esprit.rh.achat.entities.Facture;
import tn.esprit.rh.achat.entities.Fournisseur;
import tn.esprit.rh.achat.entities.Reglement;
import tn.esprit.rh.achat.entities.Stock;

import java.sql.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie les requêtes JPQL écrites à la main, sur une vraie base (H2). */
@DataJpaTest
@ActiveProfiles("test")
class RequetesPersonnaliseesTest {

	private static final Date DEBUT = Date.valueOf("2026-01-01");
	private static final Date FIN = Date.valueOf("2026-12-31");

	@Autowired
	TestEntityManager em;
	@Autowired
	StockRepository stockRepository;
	@Autowired
	FactureRepository factureRepository;
	@Autowired
	ReglementRepository reglementRepository;

	@Test
	void seulsLesStocksSousLeMinimumSontSignales() {
		em.persist(new Stock("Papier", 50, 10));
		em.persist(new Stock("Crayons", 10, 10));
		em.persist(new Stock("Encre", 5, 10));

		assertThat(stockRepository.retrieveStatusStock())
				.extracting(Stock::getLibelleStock).containsExactly("Encre");
	}

	@Test
	void leTotalIgnoreLesFacturesArchiveesEtHorsPeriode() {
		facture(100f, "2026-03-01", false, null);
		facture(50f, "2026-12-31", false, null);
		facture(999f, "2026-03-01", true, null);
		facture(999f, "2025-12-31", false, null);

		assertThat(factureRepository.getTotalFacturesEntreDeuxDates(DEBUT, FIN)).isEqualTo(150f);
	}

	@Test
	void lesFacturesDUnFournisseurExcluentCellesDesAutresEtLesArchivees() {
		Fournisseur a = em.persist(new Fournisseur());
		Fournisseur b = em.persist(new Fournisseur());
		Facture attendue = facture(100f, "2026-03-01", false, a);
		facture(200f, "2026-03-01", true, a);
		facture(300f, "2026-03-01", false, b);

		assertThat(factureRepository.getFactureByFournisseur(a)).containsExactly(attendue);
	}

	@Test
	void annulerUneFactureLArchiveEnBase() {
		Facture facture = facture(100f, "2026-03-01", false, null);

		factureRepository.updateFacture(facture.getIdFacture());
		em.clear();

		assertThat(em.find(Facture.class, facture.getIdFacture()).getArchivee()).isTrue();
	}

	@Test
	void leChiffreDAffairesIgnoreLesReglementsDesFacturesArchivees() {
		Facture active = facture(100f, "2026-03-01", false, null);
		Facture archivee = facture(100f, "2026-03-01", true, null);
		reglement(active, 40f);
		reglement(active, 20f);
		reglement(archivee, 100f);

		assertThat(reglementRepository.getChiffreAffaireEntreDeuxDate(DEBUT, FIN)).isEqualTo(60f);
	}

	@Test
	void lesReglementsSontFiltresParFacture() {
		Facture f1 = facture(100f, "2026-03-01", false, null);
		Facture f2 = facture(100f, "2026-03-01", false, null);
		Reglement attendu = reglement(f1, 40f);
		reglement(f2, 20f);

		List<Reglement> resultat = reglementRepository.retrieveReglementByFacture(f1.getIdFacture());

		assertThat(resultat).containsExactly(attendu);
	}

	private Facture facture(float montant, String date, boolean archivee, Fournisseur fournisseur) {
		Facture facture = new Facture();
		facture.setMontantFacture(montant);
		facture.setDateCreationFacture(Date.valueOf(date));
		facture.setArchivee(archivee);
		facture.setFournisseur(fournisseur);
		return em.persist(facture);
	}

	private Reglement reglement(Facture facture, float montant) {
		Reglement reglement = new Reglement();
		reglement.setMontantPaye(montant);
		reglement.setDateReglement(Date.valueOf("2026-04-01"));
		reglement.setFacture(facture);
		return em.persist(reglement);
	}
}

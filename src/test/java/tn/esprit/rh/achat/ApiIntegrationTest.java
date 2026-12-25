package tn.esprit.rh.achat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.rh.achat.entities.Facture;
import tn.esprit.rh.achat.entities.Fournisseur;
import tn.esprit.rh.achat.entities.Produit;
import tn.esprit.rh.achat.entities.Reglement;
import tn.esprit.rh.achat.entities.SecteurActivite;
import tn.esprit.rh.achat.entities.Stock;
import tn.esprit.rh.achat.repositories.FactureRepository;
import tn.esprit.rh.achat.repositories.FournisseurRepository;
import tn.esprit.rh.achat.repositories.ProduitRepository;
import tn.esprit.rh.achat.repositories.ReglementRepository;
import tn.esprit.rh.achat.repositories.SecteurActiviteRepository;
import tn.esprit.rh.achat.repositories.StockRepository;

import java.sql.Date;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Démarre toute l'application et l'appelle par son API, avec une base H2. */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTest {

	@Autowired
	MockMvc mvc;
	@Autowired
	StockRepository stockRepository;
	@Autowired
	ProduitRepository produitRepository;
	@Autowired
	FournisseurRepository fournisseurRepository;
	@Autowired
	SecteurActiviteRepository secteurRepository;
	@Autowired
	FactureRepository factureRepository;
	@Autowired
	ReglementRepository reglementRepository;

	@Test
	void lApplicationDemarreEtSeDeclareEnBonneSante() throws Exception {
		mvc.perform(get("/actuator/health"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void lesMetriquesPrometheusSontExposees() throws Exception {
		mvc.perform(get("/actuator/prometheus"))
				.andExpect(status().isOk()).andExpect(content().string(containsString("application=\"achat\"")));
	}

	@Test
	void laDocumentationDecritLesRoutes() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.paths['/stock/add-stock']").exists());
	}

	/** Ajoute, liste, modifie puis supprime un élément de chaque ressource. */
	@ParameterizedTest(name = "{0}")
	@CsvSource({
			"/stock,           stock,            retrieve-all-stocks,           idStock,            libelleStock",
			"/produit,         produit,          retrieve-all-produits,         idProduit,          libelleProduit",
			"/categorieProduit,categorieProduit, retrieve-all-categorieProduit, idCategorieProduit, libelleCategorie",
			"/secteurActivite, secteurActivite,  retrieve-all-secteurActivite,  idSecteurActivite,  libelleSecteurActivite",
			"/operateur,       operateur,        retrieve-all-operateurs,       idOperateur,        nom",
	})
	void cycleDeVieDUneRessource(String base, String nom, String liste, String id, String champ) throws Exception {
		mvc.perform(post(base + "/add-" + nom).contentType(MediaType.APPLICATION_JSON)
						.content("{\"" + champ + "\":\"avant\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$." + id).isNumber());

		String json = mvc.perform(get(base + "/" + liste))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
				.andReturn().getResponse().getContentAsString();
		int cle = com.jayway.jsonpath.JsonPath.read(json, "$[0]." + id);

		mvc.perform(put(base + "/modify-" + nom).contentType(MediaType.APPLICATION_JSON)
						.content("{\"" + id + "\":" + cle + ",\"" + champ + "\":\"après\"}"))
				.andExpect(status().isOk());
		mvc.perform(get(base + "/retrieve-" + nom + "/" + cle))
				.andExpect(jsonPath("$." + champ).value("après"));

		mvc.perform(delete(base + "/remove-" + nom + "/" + cle)).andExpect(status().isOk());
		mvc.perform(get(base + "/" + liste)).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void unFournisseurAjouteRecoitUneDateDeCollaboration() throws Exception {
		mvc.perform(post("/fournisseur/add-fournisseur").contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"F1\",\"categorieFournisseur\":\"ORDINAIRE\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.detailFournisseur.dateDebutCollaboration").isNotEmpty());
	}

	@Test
	void unFournisseurEstModifiePuisSupprime() throws Exception {
		mvc.perform(post("/fournisseur/add-fournisseur").contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"F1\"}")).andExpect(status().isOk());
		Fournisseur fournisseur = fournisseurRepository.findAll().get(0);

		mvc.perform(put("/fournisseur/modify-fournisseur").contentType(MediaType.APPLICATION_JSON)
						.content("{\"idFournisseur\":" + fournisseur.getIdFournisseur()
								+ ",\"code\":\"F2\",\"detailFournisseur\":{\"email\":\"f2@example.com\"}}"))
				.andExpect(status().isOk());
		mvc.perform(get("/fournisseur/retrieve-fournisseur/{id}", fournisseur.getIdFournisseur()))
				.andExpect(jsonPath("$.code").value("F2"))
				.andExpect(jsonPath("$.detailFournisseur.email").value("f2@example.com"));

		mvc.perform(delete("/fournisseur/remove-fournisseur/{id}", fournisseur.getIdFournisseur()))
				.andExpect(status().isOk());
		mvc.perform(get("/fournisseur/retrieve-all-fournisseurs")).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void uneFactureEstAjouteePuisRelue() throws Exception {
		mvc.perform(post("/facture/add-facture").contentType(MediaType.APPLICATION_JSON)
						.content("{\"montantFacture\":120.5,\"dateCreationFacture\":\"2026-03-01\"}"))
				.andExpect(status().isOk());
		Facture facture = factureRepository.findAll().get(0);

		mvc.perform(get("/facture/retrieve-facture/{id}", facture.getIdFacture()))
				.andExpect(jsonPath("$.montantFacture").value(120.5));
		mvc.perform(get("/facture/retrieve-all-factures")).andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	void lesReglementsSontListesParFactureEtTotalises() throws Exception {
		mvc.perform(post("/reglement/add-reglement").contentType(MediaType.APPLICATION_JSON)
				.content("{\"montantPaye\":70,\"dateReglement\":\"2026-04-01\"}")).andExpect(status().isOk());
		Reglement reglement = reglementRepository.findAll().iterator().next();
		Facture facture = facture(100f, null);
		reglement.setFacture(facture);

		mvc.perform(get("/reglement/retrieve-reglement/{id}", reglement.getIdReglement()))
				.andExpect(jsonPath("$.montantPaye").value(70.0));
		mvc.perform(get("/reglement/retrieve-all-reglements")).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/reglement/retrieveReglementByFacture/{id}", facture.getIdFacture()))
				.andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/reglement/getChiffreAffaireEntreDeuxDate/2026-01-01/2026-12-31"))
				.andExpect(content().string("70.0"));
	}

	@Test
	void unProduitEstRattacheAUnStock() throws Exception {
		Produit produit = produitRepository.save(new Produit());
		Stock stock = stockRepository.save(new Stock("Papier", 50, 10));

		mvc.perform(put("/produit/assignProduitToStock/{p}/{s}", produit.getIdProduit(), stock.getIdStock()))
				.andExpect(status().isOk());

		assertThat(produitRepository.findById(produit.getIdProduit()).orElseThrow().getStock()).isEqualTo(stock);
	}

	@Test
	void unSecteurEstRattacheAUnFournisseur() throws Exception {
		Fournisseur fournisseur = new Fournisseur();
		fournisseur.setSecteurActivites(new HashSet<>());
		fournisseurRepository.save(fournisseur);
		SecteurActivite secteur = secteurRepository.save(new SecteurActivite());

		mvc.perform(put("/fournisseur/assignSecteurActiviteToFournisseur/{s}/{f}",
				secteur.getIdSecteurActivite(), fournisseur.getIdFournisseur())).andExpect(status().isOk());

		assertThat(fournisseur.getSecteurActivites()).containsExactly(secteur);
	}

	@Test
	void lesFacturesDUnFournisseurSontListeesSaufLesAnnulees() throws Exception {
		Fournisseur fournisseur = fournisseurRepository.save(new Fournisseur());
		facture(100f, fournisseur);
		Facture annulee = facture(50f, fournisseur);

		mvc.perform(put("/facture/cancel-facture/{id}", annulee.getIdFacture())).andExpect(status().isOk());

		mvc.perform(get("/facture/getFactureByFournisseur/{id}", fournisseur.getIdFournisseur()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].montantFacture").value(100.0));
	}

	@Test
	void leTauxDeRecouvrementCompareReglementsEtFactures() throws Exception {
		Reglement reglement = new Reglement();
		reglement.setMontantPaye(50f);
		reglement.setDateReglement(Date.valueOf("2026-04-01"));
		reglement.setFacture(facture(200f, null));
		reglementRepository.save(reglement);

		mvc.perform(get("/facture/pourcentageRecouvrement/2026-01-01/2026-12-31"))
				.andExpect(status().isOk()).andExpect(content().string("25.0"));
	}

	@Test
	void leTauxDeRecouvrementVautZeroSansFacture() throws Exception {
		mvc.perform(get("/facture/pourcentageRecouvrement/2020-01-01/2020-12-31"))
				.andExpect(status().isOk()).andExpect(content().string("0.0"));
	}

	private Facture facture(float montant, Fournisseur fournisseur) {
		Facture facture = new Facture();
		facture.setMontantFacture(montant);
		facture.setDateCreationFacture(Date.valueOf("2026-03-01"));
		facture.setArchivee(false);
		facture.setFournisseur(fournisseur);
		return factureRepository.save(facture);
	}
}

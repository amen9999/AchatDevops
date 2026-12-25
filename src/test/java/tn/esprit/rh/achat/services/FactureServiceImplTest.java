package tn.esprit.rh.achat.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.rh.achat.entities.Facture;
import tn.esprit.rh.achat.entities.Operateur;
import tn.esprit.rh.achat.repositories.DetailFactureRepository;
import tn.esprit.rh.achat.repositories.FactureRepository;
import tn.esprit.rh.achat.repositories.FournisseurRepository;
import tn.esprit.rh.achat.repositories.OperateurRepository;
import tn.esprit.rh.achat.repositories.ProduitRepository;

import java.util.Date;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FactureServiceImplTest {

	@Mock
	FactureRepository factureRepository;
	@Mock
	OperateurRepository operateurRepository;
	@Mock
	DetailFactureRepository detailFactureRepository;
	@Mock
	FournisseurRepository fournisseurRepository;
	@Mock
	ProduitRepository produitRepository;
	@Mock
	ReglementServiceImpl reglementService;

	@InjectMocks
	FactureServiceImpl factureService;

	@Test
	void pourcentageRecouvrementComparesPaymentsToInvoices() {
		Date start = new Date(0);
		Date end = new Date();
		when(factureRepository.getTotalFacturesEntreDeuxDates(start, end)).thenReturn(200f);
		when(reglementService.getChiffreAffaireEntreDeuxDate(start, end)).thenReturn(50f);

		assertEquals(25f, factureService.pourcentageRecouvrement(start, end), 0.001f);
	}

	@Test
	void cancelFactureArchivesTheInvoice() {
		Facture facture = new Facture();
		when(factureRepository.findById(1L)).thenReturn(Optional.of(facture));

		factureService.cancelFacture(1L);

		assertTrue(facture.getArchivee());
		verify(factureRepository).save(facture);
		verify(factureRepository).updateFacture(1L);
	}

	@Test
	void assignOperateurToFactureAddsTheInvoice() {
		Facture facture = new Facture();
		Operateur operateur = new Operateur();
		operateur.setFactures(new HashSet<>());
		when(factureRepository.findById(1L)).thenReturn(Optional.of(facture));
		when(operateurRepository.findById(2L)).thenReturn(Optional.of(operateur));

		factureService.assignOperateurToFacture(2L, 1L);

		assertTrue(operateur.getFactures().contains(facture));
		verify(operateurRepository).save(operateur);
	}
}

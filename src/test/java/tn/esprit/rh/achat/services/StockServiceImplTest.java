package tn.esprit.rh.achat.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.rh.achat.entities.Stock;
import tn.esprit.rh.achat.repositories.StockRepository;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

	@Mock
	StockRepository stockRepository;

	@InjectMocks
	StockServiceImpl stockService;

	@Test
	void retrieveAllStocksReturnsEveryStock() {
		when(stockRepository.findAll()).thenReturn(Arrays.asList(
				new Stock("Papier", 50, 10), new Stock("Encre", 5, 10)));

		assertEquals(2, stockService.retrieveAllStocks().size());
	}

	@Test
	void addStockSavesTheStock() {
		Stock stock = new Stock("Papier", 50, 10);
		when(stockRepository.save(stock)).thenReturn(stock);

		assertSame(stock, stockService.addStock(stock));
	}

	@Test
	void retrieveStockReturnsNullWhenNotFound() {
		when(stockRepository.findById(99L)).thenReturn(Optional.empty());

		assertNull(stockService.retrieveStock(99L));
	}

	@Test
	void deleteStockDeletesById() {
		stockService.deleteStock(1L);

		verify(stockRepository).deleteById(1L);
	}

	@Test
	void retrieveStatusStockListsStocksBelowTheMinimum() {
		when(stockRepository.retrieveStatusStock())
				.thenReturn(Collections.singletonList(new Stock("Encre", 5, 10)));

		String status = stockService.retrieveStatusStock();

		assertTrue(status.contains("le stock Encre a une quantité de 5"));
		assertTrue(status.contains("quantité minimale a ne pas dépasser de 10"));
	}

	@Test
	void retrieveStatusStockIsEmptyWhenAllStocksAreFine() {
		when(stockRepository.retrieveStatusStock()).thenReturn(Collections.emptyList());

		assertEquals("", stockService.retrieveStatusStock());
	}
}

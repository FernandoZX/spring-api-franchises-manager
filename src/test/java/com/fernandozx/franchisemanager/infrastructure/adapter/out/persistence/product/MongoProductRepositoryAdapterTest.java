package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MongoProductRepositoryAdapterTest {

    @Mock
    private SpringDataProductRepository springDataRepository;

    private MongoProductRepositoryAdapter adapter;

    private final UUID id = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adapter = new MongoProductRepositoryAdapter(springDataRepository, new ProductPersistenceMapper());
    }

    private ProductDocument document(String name, int stock) {
        return ProductDocument.builder().id(id).branchId(branchId).name(name).stock(stock).build();
    }

    private Product product(String name, int stock) {
        return Product.builder().id(id).branchId(branchId).name(name).stock(stock).build();
    }

    @Test
    void create_insertsAndMapsBackToDomain() {
        when(springDataRepository.insert(any(ProductDocument.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(adapter.create(product("Burger", 5)))
                .assertNext(saved -> {
                    assertThat(saved.getId()).isEqualTo(id);
                    assertThat(saved.getBranchId()).isEqualTo(branchId);
                    assertThat(saved.getName()).isEqualTo("Burger");
                    assertThat(saved.getStock()).isEqualTo(5);
                })
                .verifyComplete();

        verify(springDataRepository, never()).save(any(ProductDocument.class));
    }

    @Test
    void create_translatesDuplicateKeyToAlreadyExistsInBranch() {
        when(springDataRepository.insert(any(ProductDocument.class))).thenReturn(Mono.error(new DuplicateKeyException("dup")));

        StepVerifier.create(adapter.create(product("Burger", 5)))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductAlreadyExistsException.class)
                        .hasMessageContaining("Burger")
                        .hasMessageContaining(branchId.toString()))
                .verify();
    }

    @Test
    void save_persistsProductWithItsBranch() {
        when(springDataRepository.save(any(ProductDocument.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(adapter.save(product("Burger", 12)))
                .assertNext(saved -> assertThat(saved.getStock()).isEqualTo(12))
                .verifyComplete();

        ArgumentCaptor<ProductDocument> captor = ArgumentCaptor.forClass(ProductDocument.class);
        verify(springDataRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(id);
        assertThat(captor.getValue().getBranchId()).isEqualTo(branchId);
        assertThat(captor.getValue().getStock()).isEqualTo(12);
    }

    @Test
    void save_translatesDuplicateKeyToAlreadyExists() {
        when(springDataRepository.save(any(ProductDocument.class))).thenReturn(Mono.error(new DuplicateKeyException("dup")));

        StepVerifier.create(adapter.save(product("Taken", 1)))
                .expectError(ProductAlreadyExistsException.class)
                .verify();
    }

    @Test
    void findById_mapsDocumentToDomain() {
        when(springDataRepository.findById(id)).thenReturn(Mono.just(document("Burger", 5)));

        StepVerifier.create(adapter.findById(id))
                .assertNext(found -> {
                    assertThat(found.getBranchId()).isEqualTo(branchId);
                    assertThat(found.getName()).isEqualTo("Burger");
                    assertThat(found.getStock()).isEqualTo(5);
                })
                .verifyComplete();
    }

    @Test
    void findById_completesEmptyWhenMissing() {
        when(springDataRepository.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(adapter.findById(id))
                .verifyComplete();
    }

    @Test
    void findAll_mapsEveryDocument() {
        when(springDataRepository.findAll()).thenReturn(Flux.just(document("A", 1), document("B", 2)));

        StepVerifier.create(adapter.findAll().map(Product::getName))
                .expectNext("A", "B")
                .verifyComplete();
    }

    @Test
    void findByBranchIdPaged_requestsPageSortedByNameAndMapsDocuments() {
        when(springDataRepository.findByBranchIdOrderByNameAsc(eq(branchId), any(Pageable.class)))
                .thenReturn(Flux.just(document("A", 1), document("B", 2)));

        StepVerifier.create(adapter.findByBranchId(branchId, 1, 10).map(Product::getName))
                .expectNext("A", "B")
                .verifyComplete();

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(springDataRepository).findByBranchIdOrderByNameAsc(eq(branchId), captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(Sort.by("name"));
    }

    @Test
    void findByBranchIdPaged_completesEmptyWhenPageHasNoData() {
        when(springDataRepository.findByBranchIdOrderByNameAsc(eq(branchId), any(Pageable.class)))
                .thenReturn(Flux.empty());

        StepVerifier.create(adapter.findByBranchId(branchId, 9, 20))
                .verifyComplete();
    }

    @Test
    void findByBranchId_mapsEveryDocumentOfThatBranch() {
        when(springDataRepository.findByBranchIdOrderByNameAsc(branchId)).thenReturn(Flux.just(document("A", 1), document("B", 2)));

        StepVerifier.create(adapter.findByBranchId(branchId).map(Product::getName))
                .expectNext("A", "B")
                .verifyComplete();
    }

    @Test
    void existsByBranchId_delegatesToRepository() {
        when(springDataRepository.existsByBranchId(branchId)).thenReturn(Mono.just(false));

        StepVerifier.create(adapter.existsByBranchId(branchId))
                .expectNext(false)
                .verifyComplete();
    }

    @Test
    void findByBranchIdOrderByStockDesc_mapsEveryDocumentKeepingTheRepositoryOrder() {
        when(springDataRepository.findByBranchIdOrderByStockDescNameAsc(branchId))
                .thenReturn(Flux.just(document("Burger", 40), document("Fries", 10)));

        StepVerifier.create(adapter.findByBranchIdOrderByStockDesc(branchId))
                .assertNext(first -> {
                    assertThat(first.getName()).isEqualTo("Burger");
                    assertThat(first.getStock()).isEqualTo(40);
                })
                .assertNext(second -> assertThat(second.getStock()).isEqualTo(10))
                .verifyComplete();
    }

    @Test
    void findByBranchIdOrderByStockDesc_completesEmptyWhenBranchHasNoProducts() {
        when(springDataRepository.findByBranchIdOrderByStockDescNameAsc(branchId)).thenReturn(Flux.empty());

        StepVerifier.create(adapter.findByBranchIdOrderByStockDesc(branchId))
                .verifyComplete();
    }

    @Test
    void delete_emitsTrueWhenDocumentRemoved() {
        when(springDataRepository.removeById(id)).thenReturn(Mono.just(1L));

        StepVerifier.create(adapter.delete(id))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void delete_emitsFalseWhenNothingRemoved() {
        when(springDataRepository.removeById(id)).thenReturn(Mono.just(0L));

        StepVerifier.create(adapter.delete(id))
                .expectNext(false)
                .verifyComplete();
    }
}

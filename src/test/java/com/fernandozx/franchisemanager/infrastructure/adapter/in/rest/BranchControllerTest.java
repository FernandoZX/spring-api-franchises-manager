package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.branch.*;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.exception.ResourceNotAssociatedException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.advice.GlobalExceptionHandler;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper.BranchRestMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(BranchController.class)
@Import({BranchRestMapper.class, GlobalExceptionHandler.class})
class BranchControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CreateBranchUseCase createBranchUseCase;
    @MockitoBean
    private UpdateBranchUseCase updateBranchUseCase;
    @MockitoBean
    private DeleteBranchUseCase deleteBranchUseCase;
    @MockitoBean
    private GetBranchUseCase getBranchUseCase;
    @MockitoBean
    private ListBranchUseCase listBranchUseCase;

    private final UUID id = UUID.randomUUID();
    private final UUID franchiseId = UUID.randomUUID();

    private Branch branch(String name) {
        return Branch.builder().id(id).franchiseId(franchiseId).name(name).build();
    }

    @Test
    void create_returns201AndTakesFranchiseFromPath() {
        when(createBranchUseCase.createBranch(any())).thenReturn(Mono.just(branch("Main")));

        webTestClient.post().uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Main"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(id.toString())
                .jsonPath("$.franchiseId").isEqualTo(franchiseId.toString())
                .jsonPath("$.name").isEqualTo("Main");

        ArgumentCaptor<Branch> captor = ArgumentCaptor.forClass(Branch.class);
        verify(createBranchUseCase).createBranch(captor.capture());
        assertThat(captor.getValue().getFranchiseId()).isEqualTo(franchiseId);
        assertThat(captor.getValue().getName()).isEqualTo("Main");
    }

    @Test
    void create_returns400WhenNameBlank() {
        webTestClient.post().uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", " "))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.name").isEqualTo("name is required");

        verify(createBranchUseCase, never()).createBranch(any());
    }

    @Test
    void create_returns404WhenFranchiseDoesNotExist() {
        when(createBranchUseCase.createBranch(any()))
                .thenReturn(Mono.error(new FranchiseNotFoundException(franchiseId)));

        webTestClient.post().uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Main"))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Resource not found");
    }

    @Test
    void listByFranchise_usesDefaultPageAndSizeWhenNotProvided() {
        when(listBranchUseCase.getBranchesByFranchise(franchiseId, 0, 20))
                .thenReturn(Flux.just(branch("A"), branch("B")));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("A")
                .jsonPath("$[1].name").isEqualTo("B");

        verify(listBranchUseCase).getBranchesByFranchise(franchiseId, 0, 20);
    }

    @Test
    void listByFranchise_passesRequestedPageAndSize() {
        when(listBranchUseCase.getBranchesByFranchise(franchiseId, 3, 5))
                .thenReturn(Flux.just(branch("A")));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/branches?page=3&size=5", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1);

        verify(listBranchUseCase).getBranchesByFranchise(franchiseId, 3, 5);
    }

    @Test
    void listByFranchise_returnsEmptyArrayWhenPageHasNoData() {
        when(listBranchUseCase.getBranchesByFranchise(franchiseId, 0, 20)).thenReturn(Flux.empty());

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=abc"})
    void listByFranchise_returns400ForInvalidPagination(String query) {
        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/branches?" + query, franchiseId)
                .exchange()
                .expectStatus().isBadRequest();

        verify(listBranchUseCase, never()).getBranchesByFranchise(any(), anyInt(), anyInt());
    }

    @Test
    void listByFranchise_returns404WhenFranchiseDoesNotExist() {
        when(listBranchUseCase.getBranchesByFranchise(franchiseId, 0, 20))
                .thenReturn(Flux.error(new FranchiseNotFoundException(franchiseId)));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void get_returns200WhenExists() {
        when(getBranchUseCase.getBranch(id)).thenReturn(Mono.just(branch("Main")));

        webTestClient.get().uri("/api/v1/branches/{id}", id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Main")
                .jsonPath("$.franchiseId").isEqualTo(franchiseId.toString());
    }

    @Test
    void get_returns404WhenMissing() {
        when(getBranchUseCase.getBranch(id)).thenReturn(Mono.error(new BranchNotFoundException(id)));

        webTestClient.get().uri("/api/v1/branches/{id}", id)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.detail").value(detail -> assertThat(detail.toString()).contains(id.toString()));
    }

    @Test
    void get_returns400WhenIdIsNotUuid() {
        webTestClient.get().uri("/api/v1/branches/not-a-uuid")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void update_returns200AndSendsOnlyTheName() {
        when(updateBranchUseCase.updateBranch(eq(id), any())).thenReturn(Mono.just(branch("Renamed")));

        webTestClient.put().uri("/api/v1/branches/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Renamed"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Renamed");

        ArgumentCaptor<Branch> captor = ArgumentCaptor.forClass(Branch.class);
        verify(updateBranchUseCase).updateBranch(eq(id), captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Renamed");
        assertThat(captor.getValue().getFranchiseId()).isNull();
    }

    @Test
    void update_returns404WhenMissing() {
        when(updateBranchUseCase.updateBranch(eq(id), any())).thenReturn(Mono.error(new BranchNotFoundException(id)));

        webTestClient.put().uri("/api/v1/branches/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Renamed"))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void delete_returns204WhenDeleted() {
        when(deleteBranchUseCase.deleteBranch(id)).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/v1/branches/{id}", id)
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void delete_returns409WhenBranchHasProducts() {
        when(deleteBranchUseCase.deleteBranch(id))
                .thenReturn(Mono.error(new ResourceHasDependentsException("Branch", id, "products")));

        webTestClient.delete().uri("/api/v1/branches/{id}", id)
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Resource has dependents");
    }

    @Test
    void deleteFromFranchise_returns204WhenDeleted() {
        when(deleteBranchUseCase.deleteBranchFromFranchise(franchiseId, id)).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/v1/franchises/{franchiseId}/branches/{branchId}", franchiseId, id)
                .exchange()
                .expectStatus().isNoContent();

        verify(deleteBranchUseCase).deleteBranchFromFranchise(franchiseId, id);
    }

    @Test
    void deleteFromFranchise_returns404WhenBranchBelongsToAnotherFranchise() {
        when(deleteBranchUseCase.deleteBranchFromFranchise(franchiseId, id))
                .thenReturn(Mono.error(new ResourceNotAssociatedException("Branch", id, "franchise", franchiseId)));

        webTestClient.delete().uri("/api/v1/franchises/{franchiseId}/branches/{branchId}", franchiseId, id)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Resource not found")
                .jsonPath("$.detail").value(detail -> assertThat(detail.toString()).contains("does not belong to"));
    }

    @Test
    void delete_returns404WhenMissing() {
        when(deleteBranchUseCase.deleteBranch(id)).thenReturn(Mono.error(new BranchNotFoundException(id)));

        webTestClient.delete().uri("/api/v1/branches/{id}", id)
                .exchange()
                .expectStatus().isNotFound();
    }
}

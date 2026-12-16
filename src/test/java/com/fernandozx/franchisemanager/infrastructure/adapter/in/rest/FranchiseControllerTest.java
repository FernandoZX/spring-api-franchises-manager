package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.franchise.*;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.advice.GlobalExceptionHandler;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper.FranchiseRestMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(FranchiseController.class)
@Import({FranchiseRestMapper.class, GlobalExceptionHandler.class})
class FranchiseControllerTest {

    private static final String BASE = "/api/v1/franchises";

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CreateFranchiseUseCase createFranchiseUseCase;
    @MockitoBean
    private UpdateFranchiseUseCase updateFranchiseUseCase;
    @MockitoBean
    private DeleteFranchiseUseCase deleteFranchiseUseCase;
    @MockitoBean
    private GetFranchiseUseCase getFranchiseUseCase;
    @MockitoBean
    private ListFranchiseUseCase listFranchiseUseCase;

    private final UUID id = UUID.randomUUID();

    private Franchise franchise(String name) {
        return Franchise.builder().id(id).name(name).build();
    }

    @Test
    void create_returns201WithBody() {
        when(createFranchiseUseCase.createFranchise(any())).thenReturn(Mono.just(franchise("Acme")));

        webTestClient.post().uri(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Acme"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(id.toString())
                .jsonPath("$.name").isEqualTo("Acme")
                .jsonPath("$.branches").doesNotExist();
    }

    @Test
    void create_returns400WhenNameBlank() {
        webTestClient.post().uri(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", " "))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Validation failed")
                .jsonPath("$.errors.name").isEqualTo("name is required");

        verify(createFranchiseUseCase, never()).createFranchise(any());
    }

    @Test
    void create_returns409WhenNameAlreadyExists() {
        when(createFranchiseUseCase.createFranchise(any()))
                .thenReturn(Mono.error(new FranchiseAlreadyExistsException("Franchise 'Acme' already exists")));

        webTestClient.post().uri(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Acme"))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Duplicate resource");
    }

    @Test
    void list_usesDefaultPageAndSizeWhenNotProvided() {
        when(listFranchiseUseCase.getFranchises(0, 20))
                .thenReturn(Flux.just(franchise("A"), franchise("B")));

        webTestClient.get().uri(BASE)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("A")
                .jsonPath("$[1].name").isEqualTo("B");

        verify(listFranchiseUseCase).getFranchises(0, 20);
    }

    @Test
    void list_passesRequestedPageAndSize() {
        when(listFranchiseUseCase.getFranchises(3, 5)).thenReturn(Flux.just(franchise("A")));

        webTestClient.get().uri(BASE + "?page=3&size=5")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1);

        verify(listFranchiseUseCase).getFranchises(3, 5);
    }

    @Test
    void list_returnsEmptyArrayWhenPageHasNoData() {
        when(listFranchiseUseCase.getFranchises(0, 20)).thenReturn(Flux.empty());

        webTestClient.get().uri(BASE)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=abc"})
    void list_returns400ForInvalidPagination(String query) {
        webTestClient.get().uri(BASE + "?" + query)
                .exchange()
                .expectStatus().isBadRequest();

        verify(listFranchiseUseCase, never()).getFranchises(anyInt(), anyInt());
    }

    @Test
    void get_returns200WhenExists() {
        when(getFranchiseUseCase.getFranchise(id)).thenReturn(Mono.just(franchise("Acme")));

        webTestClient.get().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(id.toString())
                .jsonPath("$.name").isEqualTo("Acme");
    }

    @Test
    void get_returns404WhenMissing() {
        when(getFranchiseUseCase.getFranchise(id)).thenReturn(Mono.error(new FranchiseNotFoundException(id)));

        webTestClient.get().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Resource not found")
                .jsonPath("$.detail").value(detail -> assertThat(detail.toString()).contains(id.toString()));
    }

    @Test
    void get_returns400WhenIdIsNotUuid() {
        webTestClient.get().uri(BASE + "/not-a-uuid")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void update_returns200WithUpdatedBody() {
        when(updateFranchiseUseCase.updateFranchise(any(), any())).thenReturn(Mono.just(franchise("New")));

        webTestClient.put().uri(BASE + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "New"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("New");
    }

    @Test
    void update_returns404WhenMissing() {
        when(updateFranchiseUseCase.updateFranchise(any(), any()))
                .thenReturn(Mono.error(new FranchiseNotFoundException(id)));

        webTestClient.put().uri(BASE + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "New"))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void update_returns400WhenNameBlank() {
        webTestClient.put().uri(BASE + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", ""))
                .exchange()
                .expectStatus().isBadRequest();

        verify(updateFranchiseUseCase, never()).updateFranchise(any(), any());
    }

    @Test
    void delete_returns204WhenDeleted() {
        when(deleteFranchiseUseCase.deleteFranchise(id)).thenReturn(Mono.empty());

        webTestClient.delete().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void delete_returns409WhenFranchiseHasBranches() {
        when(deleteFranchiseUseCase.deleteFranchise(id))
                .thenReturn(Mono.error(new ResourceHasDependentsException("Franchise", id, "branches")));

        webTestClient.delete().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Resource has dependents")
                .jsonPath("$.detail").value(detail -> assertThat(detail.toString()).contains("branches"));
    }

    @Test
    void delete_returns404WhenMissing() {
        when(deleteFranchiseUseCase.deleteFranchise(id)).thenReturn(Mono.error(new FranchiseNotFoundException(id)));

        webTestClient.delete().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isNotFound();
    }
}

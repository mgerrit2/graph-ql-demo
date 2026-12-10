package com.graph.ql.graph_ql_demo.controller;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.service.personservice.PersonCommandService;
import com.graph.ql.graph_ql_demo.service.personservice.PersonQueryService;
import com.graph.ql.graph_ql_demo.service.personservice.PersonsQueryComplexService;
import com.graph.ql.graph_ql_demo.utility.CachedPersonWindow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@GraphQlTest(PersonsController.class)
class PersonsControllerTest {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private PersonsQueryComplexService personsQueryComplexSv;

    @MockitoBean
    private PersonCommandService personCommandService;

    @MockitoBean
    private PersonQueryService personQueryService;

    @Test
    void getPersons_shouldReturnListOfPersons() {
        PersonRequestDto p1 = PersonRequestDto.builder()
                .id(1L)
                .firstname("Alice")
                .lastname("Smith")
                .active(true)
                .email("alice@example.com")
                .build();
        PersonRequestDto p2 = PersonRequestDto.builder()
                .id(2L)
                .firstname("Bob")
                .lastname("Jones")
                .active(true)
                .email("bob@example.com")
                .build();

        Window<PersonRequestDto> personWindow = Window.from(
                List.of(p1, p2),
                index -> ScrollPosition.offset(index)
        );
        CachedPersonWindow cachedWindow = CachedPersonWindow.from(personWindow);

        given(personsQueryComplexSv.findAllCached(any())).willReturn(cachedWindow);

        String query = """
            query {
                persons {
                    edges {
                        node {
                            id
                            firstname
                        }
                    }
                }
            }
            """;

        graphQlTester.document(query)
                .execute()
                .path("persons.edges[*].node.firstname")
                .entityList(String.class)
                .containsExactly("Alice", "Bob");

        verify(personsQueryComplexSv).findAllCached(any());
    }

    @Test
    void personById_shouldReturnPersonWhenFound() {
        Long id = 1L;
        PersonRequestDto person = PersonRequestDto.builder()
                .id(id)
                .firstname("Alice")
                .lastname("Smith")
                .active(true)
                .email("alice@example.com")
                .build();

        given(personQueryService.personById(id)).willReturn(person);

        String query = """
                query($id: ID!) {
                    personById(id: $id) {
                        id
                        firstname
                        lastname
                        active
                        email
                    }
                }
                """;

        graphQlTester.document(query)
                .variable("id", id)
                .execute()
                .path("personById")
                .entity(PersonRequestDto.class)
                .isEqualTo(person);

        verify(personQueryService).personById(id);
    }

    @Test
    void createPerson_shouldCreateAndReturnPerson() {
        PersonRequestDto saved = PersonRequestDto.builder()
                .id(1L)
                .firstname("Alice")
                .lastname("Smith")
                .active(true)
                .email("alice@example.com")
                .build();

        given(personCommandService.create(any(PersonRequestDto.class))).willReturn(saved);

        String mutation = """
                mutation($input: PersonInput!) {
                    createPerson(input: $input) {
                        id
                        firstname
                        lastname
                        active
                        email
                    }
                }
                """;

        graphQlTester.document(mutation)
                .variable("input", Map.of(
                        "firstname", "Alice",
                        "lastname", "Smith",
                        "email", "alice@example.com"
                ))
                .execute()
                .path("createPerson")
                .entity(PersonRequestDto.class)
                .isEqualTo(saved);

        verify(personCommandService).create(any(PersonRequestDto.class));
    }

    @Test
    void updatePerson_shouldUpdateAndReturnPerson() {
        Long id = 1L;
        PersonRequestDto updated = PersonRequestDto.builder()
                .id(id)
                .firstname("Alice Updated")
                .lastname("Smith")
                .active(true)
                .email("alice.updated@example.com")
                .build();

        given(personCommandService.update(any(PersonRequestDto.class), eq(id))).willReturn(updated);

        String mutation = """
        mutation($id: ID!, $input: PersonInput!) {
            updatePerson(id: $id, input: $input) {
                id
                firstname
                lastname
                active
                email
            }
        }
        """;

        graphQlTester.document(mutation)
                .variable("id", id)
                .variable("input", Map.of(
                        "firstname", "Alice Updated",
                        "lastname", "Smith",
                        "email", "alice.updated@example.com"
                ))
                .execute()
                .path("updatePerson")
                .entity(PersonRequestDto.class)
                .isEqualTo(updated);

        verify(personCommandService).update(any(PersonRequestDto.class), eq(id));
    }

    @Test
    void deletePerson_shouldReturnTrueWhenDeleted() {
        Long id = 1L;
        given(personCommandService.delete(id)).willReturn(true);

        String mutation = """
                mutation($id: ID!) {
                    deletePerson(id: $id)
                }
                """;

        graphQlTester.document(mutation)
                .variable("id", id)
                .execute()
                .path("deletePerson")
                .entity(Boolean.class)
                .isEqualTo(true);

        verify(personCommandService).delete(id);
    }
}
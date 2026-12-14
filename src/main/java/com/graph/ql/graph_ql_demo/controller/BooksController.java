package com.graph.ql.graph_ql_demo.controller;


import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.dto.book.BookRequestDto;
import com.graph.ql.graph_ql_demo.dto.book.BookResponseDto;
import com.graph.ql.graph_ql_demo.entity.BookEntity;
import com.graph.ql.graph_ql_demo.service.booksService.BooksCommandService;
import com.graph.ql.graph_ql_demo.service.booksService.BooksQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.Map;

/**
 * GraphQL controller handling book queries, mutations, Redis cache updates,
 * and batched resolution of {@code Person.books}.
 */
@Log4j2
@Controller
@RequiredArgsConstructor
public class BooksController {

    private static final String BOOKS_FIELD = "books";

    private final BooksQueryService booksQuerySv;
    private final BooksCommandService booksCommandSv;


    @QueryMapping
    public List<BookResponseDto> booksByPersonId(@Argument Long personId) {
        return booksQuerySv.getBooksByPersonId(personId);
    }

    /**
     * Batch-loads books for all {@link PersonRequestDto} items in a single GraphQL execution
     * to avoid N+1 database queries when resolving {@code Person.books}.
     */
    @BatchMapping(typeName = "Person", field = BOOKS_FIELD)
    public Map<PersonRequestDto, List<BookResponseDto>> books(List<PersonRequestDto> persons) {
        return booksQuerySv.list(persons);
    }

    /**
     * Returns all active books (filtered by {@code @SQLRestriction("active = true")} on {@link BookEntity}).
     */
    @QueryMapping
    public List<BookResponseDto> books() {
        return booksQuerySv.listBooks();
    }

    /**
     * Returns a single book by ID, caching the response DTO in Redis under {@code books::<id>}.
     */
    @QueryMapping
    public BookResponseDto bookById(@Argument Long id) {
        return booksQuerySv.bookById(id);
    }

    /**
     * Creates a new book linked to an existing person and caches the result under {@code books::<id>}.
     */
    @MutationMapping
    public BookResponseDto createBook(@Argument("input") @Valid BookRequestDto input) {
        return booksCommandSv.createBook(input);
    }

    /**
     * Updates an existing book (including reassigning its owner if changed) and refreshes its Redis cache entry.
     */
    @MutationMapping
    public BookResponseDto updateBook(
            @Argument Long id,
            @Argument("input") @Valid BookRequestDto input) {
        return booksCommandSv.updateBook(input,id);
    }

    /**
     * Soft-deletes a book via {@code @SQLDelete} on {@link BookEntity} and evicts {@code books::<id>} from Redis.
     */
    @MutationMapping
    public boolean deleteBook(@Argument Long id) {
        return booksCommandSv.delete(id);
    }
}

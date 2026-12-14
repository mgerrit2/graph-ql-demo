package com.graph.ql.graph_ql_demo.service.booksService;

import com.graph.ql.graph_ql_demo.dto.book.BookRequestDto;
import com.graph.ql.graph_ql_demo.dto.book.BookResponseDto;
import com.graph.ql.graph_ql_demo.entity.BookEntity;
import com.graph.ql.graph_ql_demo.entity.PersonEntity;
import com.graph.ql.graph_ql_demo.mappers.BookMapper;
import com.graph.ql.graph_ql_demo.repository.BookRepository;
import com.graph.ql.graph_ql_demo.repository.PersonRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class BooksCommandService {

    private static final String BOOKS_STRING  = "books";
    private static final String BOOKS_LIST = "booksList";

    private final BookRepository bookRepository;
    private final PersonRepository personRepository;
    private final BookMapper bookMapper;

    @CachePut(value = BOOKS_STRING, key = "'book:' + #result.id", unless = "#result == null")
    @CacheEvict(value = BOOKS_LIST, allEntries = true)
    @Transactional
    public BookResponseDto createBook(@Valid BookRequestDto input) {

        PersonEntity owner = personRepository.findById(input.getPersonId())
                .orElseThrow(() -> new EntityNotFoundException("Person not found with id: " + input.getPersonId()));

        BookEntity entity = bookMapper.toEntity(input);
        entity.setPerson(owner);
        BookEntity saved = bookRepository.save(entity);

        return bookMapper.toResponseDto(saved);
    }

    @Caching(
            put = @CachePut(value = BOOKS_STRING, key = "'book:' + #id", unless = "#result == null"),
            evict = {
                    @CacheEvict(value = BOOKS_LIST, allEntries = true),
                    @CacheEvict(value = BOOKS_STRING, allEntries = true) // or evict specific person keys if tracked
            }
    )
    @Transactional
    public BookResponseDto updateBook(@Valid BookRequestDto input, Long id) {

        BookEntity existing = bookRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + id));

        if (input.getPersonId() != null && !input.getPersonId().equals(existing.getPerson().getId())) {
            PersonEntity newOwner = personRepository.findById(input.getPersonId())
                    .orElseThrow(() -> new EntityNotFoundException("Person not found with id: " + input.getPersonId()));
            existing.setPerson(newOwner);
        }

        bookMapper.updateEntityFromDto(input, existing);
        BookEntity saved = bookRepository.save(existing);
        return bookMapper.toResponseDto(saved);
    }

    @Caching(evict = {
            @CacheEvict(value = BOOKS_STRING, key = "#id"),
            @CacheEvict(value = BOOKS_LIST, allEntries = true)
    })
    @Transactional
    public boolean delete(Long id) {
        BookEntity existing = bookRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + id));

        bookRepository.delete(existing);
        return true;
    }

}

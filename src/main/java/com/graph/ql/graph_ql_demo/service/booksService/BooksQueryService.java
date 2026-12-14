package com.graph.ql.graph_ql_demo.service.booksService;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.dto.book.BookRequestDto;
import com.graph.ql.graph_ql_demo.dto.book.BookResponseDto;
import com.graph.ql.graph_ql_demo.mappers.BookMapper;
import com.graph.ql.graph_ql_demo.repository.BookRepository;
import com.graph.ql.graph_ql_demo.repository.PersonRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class BooksQueryService {

    private static final String BOOKS_STRING = "books";
    private static final String BOOKS_LIST = "booksList";

    private final BookRepository bookRepository;
    private final PersonRepository personRepository;
    private final BookMapper bookMapper;


    @Cacheable(value = BOOKS_STRING, key = "'person:' + #personId", unless = "#result == null")
    @Transactional(readOnly = true)
    public List<BookResponseDto> getBooksByPersonId(Long personId) {
        if (!personRepository.existsById(personId)) {
            throw new IllegalArgumentException("Person not found: " + personId);
        }

        return bookRepository.findByPersonIdIn(List.of(personId)).stream()
            .map(bookMapper::toResponseDto)
                .toList();

    }

    /**
     * caching here is not a good idee
     * @param persons
     * @return
     */
    @Transactional(readOnly = true)
    public Map<PersonRequestDto, List<BookResponseDto>> list(List<PersonRequestDto> persons) {

        List<Long> personIds = persons.stream()
                .map(PersonRequestDto::getId)
                .toList();

        Map<Long, List<BookResponseDto>> booksByPersonId = bookRepository.findByPersonIdIn(personIds)
                .stream()
                .collect(Collectors.groupingBy(
                        book -> book.getPerson().getId(),
                        Collectors.mapping(bookMapper::toResponseDto, Collectors.toList())
                ));

        return persons.stream()
                .collect(Collectors.toMap(
                        person -> person,
                        person -> booksByPersonId.getOrDefault(person.getId(), List.of())
                ));
    }

    @Cacheable(value = BOOKS_LIST, key = "'all'", unless = "#result == null")
    @Transactional(readOnly = true)
    public List<BookResponseDto> listBooks() {
        return bookMapper.toResponseDtoList(bookRepository.findAll());
    }


    @Cacheable(value = BOOKS_STRING, key = "'book:' + #id", unless = "#result == null")
    @Transactional(readOnly = true)
    public BookResponseDto bookById(Long id) {
        return bookRepository.findById(id)
                .map(bookMapper::toResponseDto)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + id));
    }


}

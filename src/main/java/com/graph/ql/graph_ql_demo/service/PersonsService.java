package com.graph.ql.graph_ql_demo.service;

import com.graph.ql.graph_ql_demo.controller.CachedPersonWindow;
import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.entity.PersonEntity;
import com.graph.ql.graph_ql_demo.mappers.PersonMapper;
import com.graph.ql.graph_ql_demo.repository.PersonRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.*;
import org.springframework.graphql.data.query.ScrollSubrange;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service layer managing CRUD operations and paginated/scrolled queries for {@link PersonEntity}.
 */
@RequiredArgsConstructor
@Service
public class PersonsService {

    private final PersonRepository personRs;
    private final PersonMapper personMapper;

    private final static String PERSONS_LIST = "personsList";
    private final static String PERSONS_STRING = "persons";

    /**
     * Retrieves all persons and maps them to response DTOs within a read-only transaction.
     */
    @Cacheable(value = PERSONS_LIST, key = "'all'")
    @Transactional(readOnly = true)
    public List<PersonRequestDto>  findAll() {
        return this.personMapper.toResponseDtoList(personRs.findAll());
    }

    @Cacheable(
            value = PERSONS_LIST,
            key = "(#subrange != null && #subrange.position().isPresent() ? #subrange.position().get().toString() : 'START') + ':' + (#subrange != null && #subrange.count().isPresent() ? #subrange.count().getAsInt() : 5)"
    )

    @Transactional(readOnly = true)
    public CachedPersonWindow findAllCached(ScrollSubrange subrange) {
        return CachedPersonWindow.from(findAll(subrange));
    }

    /**
     * Executes a cursor/scroll-paginated query for persons and maps each item to a DTO.
     */
    @Transactional(readOnly = true)
    public Window<PersonRequestDto> findAll(ScrollSubrange subrange) {

        // Reads the requested page size,end default to 20 records
        int limit = subrange.count().orElse(5);

        // Extracts the cursor/scroll position from the subrange, defaulting to offset 0
        ScrollPosition position = subrange.position()
                .orElse(ScrollPosition.offset());

        // Scroll pagination relies on a consistent, unique sort order
        // so pages don't skip or repeat rows as you move forward/backward.
        Sort sort = Sort.by(Sort.Direction.ASC, "id");

        // Creates an empty PersonEntity probe and configures
        // ExampleMatcher.matching().withIgnorePaths("active", "version").
        ExampleMatcher matcher = ExampleMatcher.matching()
                .withIgnorePaths("active", "version");

        // Fluent query execution
        Window<PersonEntity> entityWindow = personRs.findBy(
                Example.of(new PersonEntity(), matcher),
                query -> query
                        .sortBy(sort)
                        .limit(limit)
                        .scroll(position)
        );

        return entityWindow.map(personMapper::toResponseDto);
    }

    /**
     * Validates and persists a new person from the given DTO.
     */
    @CacheEvict(value = PERSONS_LIST, allEntries = true)
    @Transactional
    public PersonRequestDto create(@Valid PersonRequestDto input) {

        PersonEntity entity = this.personMapper.toEntity(input);

        personRs.save(entity);

        return this.personMapper.toResponseDto(entity);
    }

    /**
     * Updates an existing person by ID or throws {@link EntityNotFoundException} if not found.
     */
    @Caching(
            put = @CachePut(value = PERSONS_STRING, key = "#id"),
            evict = @CacheEvict(value = PERSONS_LIST, allEntries = true)
    )
    @Transactional
    public PersonRequestDto update(@Valid PersonRequestDto input, Long  id) {

        PersonEntity existing = personRs.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Person not found with id: " + id));

        this.personMapper.updateEntityFromDto(input, existing);
        PersonEntity saved = personRs.save(existing);

        return this.personMapper.toResponseDto(saved);
    }

    /**
     * Deletes an existing person by ID or throws {@link EntityNotFoundException} if not found.
     */
    @Caching(evict = {
            @CacheEvict(value = PERSONS_STRING, key = "#id"),
            @CacheEvict(value = PERSONS_LIST, allEntries = true)
    })
    @Transactional
    public boolean delete(Long id) {

        PersonEntity existing = personRs.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Person not found with id: " + id));

        personRs.delete(existing);

        return true;
    }

    /**
     * Retrieves a single person mapped to a DTO by ID, or {@code null} if not found.
     */
    @Cacheable(value = PERSONS_STRING,
            key = "#id",
            unless = "#result == null")
    @Transactional(readOnly = true)
    public PersonRequestDto personById(Long id) {
        return personRs.findById(id)
                .map(this.personMapper::toResponseDto)
                .orElse(null);
    }

}

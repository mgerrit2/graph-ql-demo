package com.graph.ql.graph_ql_demo.service;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.entity.PersonEntity;
import com.graph.ql.graph_ql_demo.mappers.PersonMapper;
import com.graph.ql.graph_ql_demo.repository.PersonRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

    /**
     * Retrieves all persons and maps them to response DTOs within a read-only transaction.
     */
    @Transactional(readOnly = true)
    public List<PersonRequestDto>  findAll() {
        return this.personMapper.toResponseDtoList(personRs.findAll());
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
     * Finds a {@link PersonEntity} by ID, returning {@code null} when not present.
     */
    @Transactional(readOnly = true)
    public PersonEntity findById(Long id) {
        return personRs.findById(id).orElse(null);
    }

    /**
     * Validates and persists a new person from the given DTO.
     */
    @Transactional
    public PersonRequestDto create(@Valid PersonRequestDto input) {

        PersonEntity entity = this.personMapper.toEntity(input);

        personRs.save(entity);

        return this.personMapper.toResponseDto(entity);
    }

    /**
     * Updates an existing person by ID or throws {@link EntityNotFoundException} if not found.
     */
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
    @Transactional(readOnly = true)
    public PersonRequestDto personById(Long id) {
        return this.personMapper.toResponseDto(personRs.findById(id).orElse(null));
    }



}

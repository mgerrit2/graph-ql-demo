package com.graph.ql.graph_ql_demo.service.personservice;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.entity.PersonEntity;
import com.graph.ql.graph_ql_demo.mappers.PersonMapper;
import com.graph.ql.graph_ql_demo.repository.PersonRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PersonCommandService {

    private final static String PERSONS_LIST = "personsList";
    private final static String PERSONS_STRING = "persons";
    private final static String PERSONS_PAGING_LIST = "personsPagingList";

    private final PersonRepository personRs;
    private final PersonMapper personMapper;

    /**
     * Persists a new active person, caches it under {@code persons::<id>},
     * and invalidates list and paging caches.
     */
    @Caching(
            put = @CachePut(value = PERSONS_STRING, key = "#result.id", unless = "#result == null"),
            evict = {
                    @CacheEvict(value = PERSONS_LIST, allEntries = true),
                    @CacheEvict(value = PERSONS_PAGING_LIST, allEntries = true)
            }
    )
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
            evict = {
                    @CacheEvict(value = PERSONS_LIST, allEntries = true),
                    @CacheEvict(value = PERSONS_PAGING_LIST, allEntries = true)
            }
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
            @CacheEvict(value = PERSONS_LIST, allEntries = true),
            @CacheEvict(value = PERSONS_PAGING_LIST, allEntries = true)
    })
    @Transactional
    public boolean delete(Long id) {

        PersonEntity existing = personRs.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Person not found with id: " + id));

        personRs.delete(existing);

        return true;
    }

}

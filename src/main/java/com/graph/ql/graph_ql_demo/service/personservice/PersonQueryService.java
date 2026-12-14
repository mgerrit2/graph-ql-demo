package com.graph.ql.graph_ql_demo.service.personservice;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.entity.PersonEntity;
import com.graph.ql.graph_ql_demo.mappers.PersonMapper;
import com.graph.ql.graph_ql_demo.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.graphql.data.query.ScrollSubrange;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PersonQueryService {

    private static final int DEFAULT_LIMIT = 5;
    private static final int MAX_LIMIT = 100;

    private final static String PERSONS_STRING = "persons";
    private final static String PERSONS_LIST = "personsList";
    private final static String PERSONS_PAGING_LIST = "personsPagingList";

    private final PersonRepository personRs;
    private final PersonMapper personMapper;



    /**
     * Executes a cursor/scroll-paginated query for persons and maps each item to a DTO.
     */
    @Transactional(readOnly = true)
    public Window<PersonRequestDto> findAll(ScrollSubrange subrange) {
        int limit = (subrange != null && subrange.count().isPresent())
                ? Math.clamp(subrange.count().getAsInt(), 1, MAX_LIMIT)
                : DEFAULT_LIMIT;

        ScrollPosition position = (subrange != null && subrange.position().isPresent())
                ? subrange.position().get()
                : ScrollPosition.offset();

        Sort sort = Sort.by(Sort.Direction.ASC, "id");

        Window<PersonEntity> entityWindow = personRs.findAllBy(
                sort,
                position,
                Limit.of(limit)
        );

        return entityWindow.map(personMapper::toResponseDto);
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


    /**
     * Retrieves all persons and maps them to response DTOs within a read-only transaction.
     */
    @Cacheable(value = PERSONS_LIST, key = "'all'")
    @Transactional(readOnly = true)
    public List<PersonRequestDto> findAll() {
        return this.personMapper.toResponseDtoList(personRs.findAll());
    }
}



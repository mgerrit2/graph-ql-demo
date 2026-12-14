package com.graph.ql.graph_ql_demo.service.personservice;

import com.graph.ql.graph_ql_demo.utility.CachedPersonWindow;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.*;
import org.springframework.graphql.data.query.ScrollSubrange;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service layer managing compley query and still using the transaction proxies
 */
@RequiredArgsConstructor
@Service
public class PersonsQueryComplexService {

    private static final String PERSONS_PAGING_LIST = "personsPagingList";

    private final PersonQueryService personQueryService;

    @Cacheable(
            value = PERSONS_PAGING_LIST,
            key = "(#subrange != null && #subrange.position().isPresent() ? #subrange.position().get().toString() : 'START') + ':' + (#subrange != null && #subrange.count().isPresent() ? T(java.lang.Math).min(100, T(java.lang.Math).max(1, #subrange.count().getAsInt())) : 5)",
            unless = "#result == null"
    )
    @Transactional(readOnly = true)
    public CachedPersonWindow findAllCached(ScrollSubrange subrange) {
        return CachedPersonWindow.from(personQueryService.findAll(subrange));
    }
}
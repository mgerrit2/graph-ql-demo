package com.graph.ql.graph_ql_demo.controller;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.service.PersonsService;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Window;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.query.ScrollSubrange;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Log4j2
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class PersonsController {

    private final static String PERSONS_STRING = "persons";

    private final PersonsService personsSv;


    @QueryMapping(name = PERSONS_STRING)
    public Window<PersonRequestDto> getPersons(ScrollSubrange subrange) {
        return personsSv.findAllCached(subrange).toWindow();
    }

    @QueryMapping(name = "allPersons")
    public List<PersonRequestDto> allPersons(ScrollSubrange subrange) {
        return personsSv.findAll();
    }


    @QueryMapping()
    public PersonRequestDto personById(@Argument Long id) {
        return personsSv.personById(id);
    }

    @MutationMapping
    public PersonRequestDto createPerson(@Argument("input") @Valid PersonRequestDto input) {
        return personsSv.create(input);
    }

    @MutationMapping
    public PersonRequestDto updatePerson(
            @Argument Long id,
            @Argument("input") @Valid PersonRequestDto input) {

        return personsSv.update(input, id);
    }

    @MutationMapping
    public boolean deletePerson(@Argument Long id) {
        return personsSv.delete(id);
    }

}

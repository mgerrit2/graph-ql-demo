package com.graph.ql.graph_ql_demo.controller;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import com.graph.ql.graph_ql_demo.service.personservice.PersonCommandService;
import com.graph.ql.graph_ql_demo.service.personservice.PersonQueryService;


import com.graph.ql.graph_ql_demo.service.personservice.PersonsQueryComplexService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Window;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.query.ScrollSubrange;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Log4j2
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class PersonsController {

    private final static String PERSONS_STRING = "persons";

    private final PersonsQueryComplexService personsQueryComplexSv;
    private final PersonCommandService personCommandSv;
    private final PersonQueryService personQuerySv;

    @QueryMapping(name = PERSONS_STRING)
    public Window<PersonRequestDto> getPersons(ScrollSubrange subrange) {
        return personsQueryComplexSv.findAllCached(subrange).toWindow();
    }

    @QueryMapping(name = "allPersons")
    public List<PersonRequestDto> allPersons(ScrollSubrange subrange) {
        return personQuerySv.findAll();
    }


    @QueryMapping()
    public PersonRequestDto personById(@Argument Long id) {
        return personQuerySv.personById(id);
    }

    @MutationMapping
    public PersonRequestDto createPerson(@Argument("input") @Valid PersonRequestDto input) {
        return personCommandSv.create(input);
    }

    @MutationMapping
    public PersonRequestDto updatePerson(
            @Argument Long id,
            @Argument("input") @Valid PersonRequestDto input) {

        return personCommandSv.update(input, id);
    }

    @MutationMapping
    public boolean deletePerson(@Argument Long id) {
        return personCommandSv.delete(id);
    }

}

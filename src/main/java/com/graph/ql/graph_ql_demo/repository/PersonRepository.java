package com.graph.ql.graph_ql_demo.repository;

import com.graph.ql.graph_ql_demo.entity.PersonEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PersonRepository extends JpaRepository<PersonEntity, Long> {
    Window<PersonEntity> findAllBy(Sort sort, ScrollPosition position, Limit limit);
}

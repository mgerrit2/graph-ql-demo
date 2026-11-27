package com.graph.ql.graph_ql_demo.mapper;

import com.graph.ql.graph_ql_demo.dto.book.BookRequestDto;
import com.graph.ql.graph_ql_demo.dto.book.BookResponseDto;
import com.graph.ql.graph_ql_demo.entity.BookEntity;
import com.graph.ql.graph_ql_demo.mappers.BookMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BookMapperTest {

    private BookMapper bookMapper;

    @BeforeEach
    void setUp() {
        bookMapper = Mappers.getMapper(BookMapper.class);
    }

    @Test
    void toEntity_shouldMapRequestDtoAndIgnoreManagedFields() {
        BookRequestDto dto = new BookRequestDto(
                99L,
                "Clean Code",
                "978-0132350884",
                true
        );

        BookEntity entity = bookMapper.toEntity(dto);

        assertThat(entity).isNotNull();
        assertThat(entity.getTitle()).isEqualTo("Clean Code");
        assertThat(entity.getIsbn()).isEqualTo("978-0132350884");

        // Ignored targets should remain unpopulated / null
        assertThat(entity.getId()).isNull();
        assertThat(entity.getPerson()).isNull();
        assertThat(entity.getCreatedAt()).isNull();
        assertThat(entity.getCreatedBy()).isNull();
        assertThat(entity.getUpdatedAt()).isNull();
        assertThat(entity.getLastModifiedBy()).isNull();
        assertThat(entity.getVersion()).isEqualTo(0L);
    }

    @Test
    void updateEntityFromDto_shouldUpdateMappedFieldsAndPreserveManagedFields() {
        OffsetDateTime createdAt = OffsetDateTime.of(2025, 1, 1, 10, 0, 0, 0, ZoneOffset.UTC);
        OffsetDateTime updatedAt = OffsetDateTime.of(2025, 1, 2, 10, 0, 0, 0, ZoneOffset.UTC);

        BookEntity existingEntity = new BookEntity();
        existingEntity.setId(42L);
        existingEntity.setTitle("Old Title");
        existingEntity.setIsbn("000-0000000000");
        existingEntity.setCreatedAt(createdAt);
        existingEntity.setCreatedBy("system");
        existingEntity.setUpdatedAt(updatedAt);
        existingEntity.setLastModifiedBy("admin");
        existingEntity.setVersion(3L);

        BookRequestDto updateDto = new BookRequestDto(
                88L,
                "New Title",
                "978-0201633610",
                false
        );

        bookMapper.updateEntityFromDto(updateDto, existingEntity);

        assertThat(existingEntity.getTitle()).isEqualTo("New Title");
        assertThat(existingEntity.getIsbn()).isEqualTo("978-0201633610");

        // Ignored targets must stay untouched
        assertThat(existingEntity.getId()).isEqualTo(42L);
        assertThat(existingEntity.getPerson()).isNull();
        assertThat(existingEntity.getCreatedAt()).isEqualTo(createdAt);
        assertThat(existingEntity.getCreatedBy()).isEqualTo("system");
        assertThat(existingEntity.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(existingEntity.getLastModifiedBy()).isEqualTo("admin");
        assertThat(existingEntity.getVersion()).isEqualTo(3L);
    }

    @Test
    void toResponseDto_shouldMapEntityToResponseDto() {
        BookEntity entity = new BookEntity();
        entity.setId(10L);
        entity.setTitle("Designing Data-Intensive Applications");
        entity.setIsbn("978-1449373320");

        BookResponseDto response = bookMapper.toResponseDto(entity);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getTitle()).isEqualTo("Designing Data-Intensive Applications");
        assertThat(response.getIsbn()).isEqualTo("978-1449373320");
    }

    @Test
    void toResponseDtoList_shouldMapAllEntities() {
        BookEntity first = new BookEntity();
        first.setId(1L);
        first.setTitle("Book One");

        BookEntity second = new BookEntity();
        second.setId(2L);
        second.setTitle("Book Two");

        List<BookResponseDto> result = bookMapper.toResponseDtoList(List.of(first, second));

        assertThat(result)
                .hasSize(2)
                .extracting(BookResponseDto::getId, BookResponseDto::getTitle)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1L, "Book One"),
                        org.assertj.core.groups.Tuple.tuple(2L, "Book Two")
                );
    }

    @Test
    void toResponseDtoList_shouldReturnEmptyListWhenInputIsEmpty() {
        List<BookResponseDto> result = bookMapper.toResponseDtoList(List.of());

        assertThat(result).isEmpty();
    }
}
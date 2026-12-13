package com.graph.ql.graph_ql_demo.utility;

import com.graph.ql.graph_ql_demo.dto.PersonRequestDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.OffsetScrollPosition;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Serializable wrapper around a Spring Data {@link Window} of {@link PersonRequestDto} items so
 * paginated query results can be stored in and retrieved from a cache.
 *
 * <p>Captures the page content, forward-availability flag, and scroll cursor metadata (either an
 * {@link OffsetScrollPosition} or the first entry of a {@link KeysetScrollPosition}), then
 * reconstructs a {@link Window} via {@link #toWindow()}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedPersonWindow implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Items contained in this window page.
     */
    private List<PersonRequestDto> content;

    /**
     * Indicates whether more items exist after this window.
     */
    private boolean hasNext;

    /**
     * Offset value when the window uses offset-based scrolling;
     * {@code null} otherwise.
     */
    private Long offset;

    /**
     * First key column name when the window uses keyset-based scrolling;
     * {@code null} otherwise.
     */
    private String keyColumn;

    /**
     * Value corresponding to {@link #keyColumn} for keyset-based scrolling;
     * {@code null} otherwise.
     */
    private Object keyValue;

    /**
     * Scroll direction for keyset-based scrolling;
     * {@code null} when not using keyset pagination.
     */
    private ScrollPosition.Direction direction;

    /**
     * Creates a {@link CachedPersonWindow} snapshot from the given {@link Window}.
     *
     * <p>Inspects the {@link ScrollPosition} at the last element (when non-empty) to record either
     * an offset or the first keyset entry and direction.
     *
     * @param window source window of {@link PersonRequestDto} items
     * @return a serializable {@link CachedPersonWindow} representation
     */
    public static CachedPersonWindow from(Window<PersonRequestDto> window) {
        ScrollPosition position = window.isEmpty() ? null : window.positionAt(window.size() - 1);

        Long offset = null;
        String keyColumn = null;
        Object keyValue = null;
        ScrollPosition.Direction direction = null;

        if (position instanceof OffsetScrollPosition offsetPos) {
            offset = offsetPos.getOffset();
        } else if (position instanceof KeysetScrollPosition keysetPos && !keysetPos.getKeys().isEmpty()) {
            var firstKey = keysetPos.getKeys().entrySet().iterator().next();
            keyColumn = firstKey.getKey();
            keyValue = firstKey.getValue();
            direction = keysetPos.getDirection();
        }

        return CachedPersonWindow.builder()
                .content(window.getContent())
                .hasNext(window.hasNext())
                .offset(offset)
                .keyColumn(keyColumn)
                .keyValue(keyValue)
                .direction(direction)
                .build();
    }

    /**
     * Reconstructs a {@link Window} of {@link PersonRequestDto} items from the cached fields.
     *
     * <p>Uses {@link #offset} when present, or a forward/backward keyset position from
     * {@link #keyColumn} and {@link #keyValue}, defaulting to an initial offset position.
     *
     * @return reconstructed {@link Window} instance
     */
    public Window<PersonRequestDto> toWindow() {
        List<PersonRequestDto> items = content == null ? List.of() : content;

        IntFunction<ScrollPosition> positionProvider = index -> {
            if (offset != null) {
                return ScrollPosition.offset(offset);
            }
            if (keyColumn != null && keyValue != null) {
                Map<String, Object> keys = Map.of(keyColumn, keyValue);
                return direction == ScrollPosition.Direction.BACKWARD
                        ? ScrollPosition.backward(keys)
                        : ScrollPosition.forward(keys);
            }
            return ScrollPosition.offset();
        };

        return Window.from(items, positionProvider, hasNext);
    }
}
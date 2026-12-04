package com.campusoverflow.shared.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResultTest {

    @Test
    void emptyResultHasNoPages() {
        PageResult<String> result = PageResult.empty(2, 10);
        assertThat(result.items()).isEmpty();
        assertThat(result.total()).isZero();
        assertThat(result.page()).isEqualTo(2);
        assertThat(result.totalPages()).isZero();
    }

    @Test
    void totalPagesRoundsUp() {
        assertThat(new PageResult<>(List.of("a"), 7, 1, 3).totalPages()).isEqualTo(3);
        assertThat(new PageResult<>(List.of("a"), 6, 1, 3).totalPages()).isEqualTo(2);
        assertThat(new PageResult<>(List.of("a"), 1, 1, 0).totalPages()).isZero();
    }

    @Test
    void mapKeepsPagingMetadata() {
        PageResult<String> result = new PageResult<>(List.of("a", "b"), 9, 2, 3);
        PageResult<String> mapped = result.map(String::toUpperCase);
        assertThat(mapped.items()).containsExactly("A", "B");
        assertThat(mapped.total()).isEqualTo(9);
        assertThat(mapped.page()).isEqualTo(2);
        assertThat(mapped.size()).isEqualTo(3);
    }

    @Test
    void itemsAreImmutable() {
        PageResult<String> result = new PageResult<>(new ArrayList<>(List.of("a")), 1, 1, 10);
        assertThatThrownBy(() -> result.items().add("b"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
